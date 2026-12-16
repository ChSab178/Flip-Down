package com.flipanddown.app.service

import android.app.Service
import android.content.*
import android.media.AudioManager
import android.os.*
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.edit
import com.flipanddown.app.BuildConfig
import com.flipanddown.app.R
import com.flipanddown.app.data.*
import com.flipanddown.app.domain.*
import com.flipanddown.app.sensor.FlipDetector
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@AndroidEntryPoint
class FocusSessionService : Service() {
    @Inject lateinit var repo: SessionRepository
    @Inject lateinit var settings: SettingsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val alerts by lazy { Alerts(this) }
    private val wake by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FlipDown:focus")
            .apply { setReferenceCounted(false) }
    }
    private val prefs by lazy { getSharedPreferences("active", MODE_PRIVATE) }
    private var job: Job? = null
    private var simulated: Boolean? = null
    private var quit = false

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (job?.isActive == true) {
            when (intent?.action) {
                "giveUp" -> quit = true
                "down",
                "up" -> if (BuildConfig.DEBUG) simulated = intent.action == "down"
            }
            Deadline.ticks.trySend(Unit)
            return START_STICKY
        }
        if (intent?.action != "start" && !prefs.contains("id")) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(1, alerts.ongoing(Timer(Phase.Arming, window = 10000)))
        job = scope.launch {
            try {
                runSession(intent)
            } finally {
                release()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private suspend fun runSession(intent: Intent?) = coroutineScope {
        val o = settings.options.first()
        val boot = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)
        val restoring = prefs.contains("id")
        val id = prefs.getString("id", null) ?: java.util.UUID.randomUUID().toString()
        val start = prefs.getLong("start", System.currentTimeMillis())
        val label = prefs.getString("label", null) ?: intent?.getStringExtra("label").orEmpty()
        val now = SystemClock.elapsedRealtime()
        val stamp = prefs.getLong("stamp", now)
        val stale =
            restoring && (boot != prefs.getInt("boot", -1) || stamp > now || now - stamp > 15000)
        val initial =
            Timer(
                if (stale) Phase.Interrupted
                else Phase.valueOf(prefs.getString("state", "Arming")!!),
                prefs.getLong(
                    "plan",
                    (intent?.getIntExtra("minutes", 25) ?: 25).coerceIn(1, 240) * 60000L,
                ),
                prefs.getLong("focus", 0),
                prefs.getLong("window", o.int("arm", 10) * 1000L),
                prefs.getInt("flips", 0),
                prefs.getBoolean("call", false),
            )
        val sessionTimer =
            SessionTimer(SystemClock::elapsedRealtime, initial, o.int("warn", 10) * 1000L, stamp)
        val audio = getSystemService(AudioManager::class.java)
        var down = initial.phase == Phase.Running
        // Renew the wake lock here so it expires if the session loop stalls.
        var renewAt = now
        val sensor = launch {
            FlipDetector(this@FocusSessionService, o.int("sensitivity", 1)).orientation.collect {
                down = it == Orientation.FACE_DOWN
                Deadline.ticks.trySend(Unit)
            }
            Toast.makeText(applicationContext, R.string.sensor_missing, Toast.LENGTH_LONG).show()
        }
        var previous = Timer()
        var alerted = false
        val power = getSystemService(PowerManager::class.java)
        var saved = 0L
        while (isActive) {
            val mode = audio.mode
            val call =
                mode == AudioManager.MODE_RINGTONE ||
                    mode == AudioManager.MODE_IN_CALL ||
                    mode == AudioManager.MODE_IN_COMMUNICATION
            val timer = sessionTimer.step(simulated ?: down, call, quit)
            quit = false
            val changed = timer.phase != previous.phase || timer.call != previous.call
            val moment = SystemClock.elapsedRealtime()
            if (timer.active && moment >= renewAt) {
                wake.acquire(120_000L)
                renewAt = moment + 60_000L
            }
            if (!timer.active) {
                sensor.cancelAndJoin()
                // Keep CPU access through the history write and completion notification.
                // The enclosing finally releases the wake lock even if persistence fails.
                Deadline.update(this@FocusSessionService)
                alerts.manager.cancel(2)
                if (timer.phase != Phase.NotStarted && timer.phase != Phase.Idle) {
                    val status =
                        when (timer.phase) {
                            Phase.Completed -> Status.COMPLETED
                            Phase.Failed -> Status.FAILED
                            else -> Status.INTERRUPTED
                        }
                    repo.record(
                        Session(
                            id,
                            start,
                            if (stale) prefs.getLong("wall", start) else System.currentTimeMillis(),
                            timer.plan,
                            timer.focus,
                            status,
                            timer.flips,
                            label,
                        )
                    )
                    if (timer.phase == Phase.Completed) alerts.feedback(o, success = true)
                    val title =
                        when (timer.phase) {
                            Phase.Completed -> R.string.finished
                            Phase.Failed -> R.string.failed
                            else -> R.string.interrupted
                        }
                    if (!Visibility.resumed || !power.isInteractive)
                        alerts.manager.notify(
                            3,
                            alerts
                                .base("reminders")
                                .setSilent(true)
                                .setContentTitle(getString(title))
                                .build(),
                        )
                }
                withContext(Dispatchers.IO) { prefs.edit(commit = true) { clear() } }
                repo.publish(timer)
                break
            }
            repo.publish(timer)
            if (changed) {
                Deadline.update(this@FocusSessionService, timer)
                alerts.manager.notify(1, alerts.ongoing(timer))
                if (timer.phase == Phase.Warning && !timer.call) alerts.feedback(o)
            }
            val urgent =
                needsAlert(
                    timer.phase == Phase.Warning,
                    timer.call,
                    Visibility.resumed,
                    power.isInteractive,
                )
            if (urgent != alerted) {
                if (urgent) alerts.manager.notify(2, alerts.ongoing(timer, true))
                else alerts.manager.cancel(2)
                alerted = urgent
            }
            if (
                timer.phase == Phase.Warning &&
                    !timer.call &&
                    timer.seconds in 1..3 &&
                    timer.seconds != previous.seconds
            )
                alerts.feedback(o, tick = true)
            if (changed || moment - saved >= 1000) {
                saved = moment
                withContext(Dispatchers.IO) {
                    prefs.edit(commit = true) {
                        putString("id", id)
                        putLong("start", start)
                        putString("label", label)
                        putInt("boot", boot)
                        putLong("stamp", moment)
                        putLong("wall", System.currentTimeMillis())
                        putString("state", timer.phase.name)
                        putLong("plan", timer.plan)
                        putLong("focus", timer.focus)
                        putLong("window", timer.window)
                        putInt("flips", timer.flips)
                        putBoolean("call", timer.call)
                    }
                }
            }
            previous = timer
            withTimeoutOrNull(100) { Deadline.ticks.receive() }
        }
    }

    private fun release() {
        Deadline.update(this)
        alerts.manager.cancel(2)
        if (wake.isHeld) wake.release()
    }

    override fun onDestroy() {
        scope.cancel()
        release()
        super.onDestroy()
    }
}
