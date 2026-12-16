package com.flipanddown.app.service

import android.app.*
import android.content.*
import android.media.*
import android.os.*
import androidx.core.app.NotificationCompat
import com.flipanddown.app.MainActivity
import com.flipanddown.app.R
import com.flipanddown.app.data.Options
import com.flipanddown.app.domain.*

class Alerts(private val context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)

    init {
        listOf(
                Triple("session", R.string.session, NotificationManager.IMPORTANCE_LOW),
                Triple("warning", R.string.warn, NotificationManager.IMPORTANCE_HIGH),
                Triple("reminders", R.string.reminders, NotificationManager.IMPORTANCE_DEFAULT),
            )
            .forEach { (id, title, importance) ->
                manager.createNotificationChannel(
                    NotificationChannel(id, context.getString(title), importance).apply {
                        if (id != "reminders") setSound(null, null)
                    }
                )
            }
    }

    private fun open(quit: Boolean = false) =
        PendingIntent.getActivity(
            context,
            if (quit) 1 else 0,
            Intent(context, MainActivity::class.java)
                .setAction(if (quit) "quit" else "open")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun base(channel: String) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.mark)
            .setContentIntent(open())
            .setAutoCancel(true)

    fun ongoing(s: Timer, urgent: Boolean = false): Notification {
        val remaining = if (s.phase == Phase.Running) s.plan - s.focus else s.window
        val title =
            when (s.phase) {
                Phase.Arming -> R.string.arming
                Phase.Warning -> if (s.call) R.string.call_hold else R.string.warning
                else -> R.string.running
            }
        val n =
            base(if (urgent) "warning" else "session")
                .setContentTitle(context.getString(title))
                .setOngoing(true)
                .setAutoCancel(false)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setWhen(System.currentTimeMillis() + remaining)
                .setShowWhen(!s.call)
                .setUsesChronometer(!s.call)
                .setChronometerCountDown(true)
                .addAction(0, context.getString(R.string.give_up), open(true))
        if (!urgent) n.setSilent(true).setOnlyAlertOnce(true)
        if (urgent)
            n.setFullScreenIntent(open(), true).setPriority(NotificationCompat.PRIORITY_HIGH)
        return n.build()
    }

    @Suppress("DEPRECATION")
    fun feedback(o: Options, success: Boolean = false, tick: Boolean = false) {
        if (o.enabled("haptic")) {
            val vibrator = context.getSystemService(Vibrator::class.java)
            if (vibrator.hasVibrator())
                vibrator.vibrate(
                    when {
                        tick -> VibrationEffect.createOneShot(55, 160)
                        success -> VibrationEffect.createWaveform(longArrayOf(0, 90, 120, 180), -1)
                        else -> VibrationEffect.createOneShot(450, 255)
                    }
                )
        }
        if (!tick && o.enabled("sound") && o.enabled(if (success) "chime" else "alarm", success)) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                tone.startTone(
                    if (success) ToneGenerator.TONE_PROP_ACK
                    else ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
                    750,
                )
                Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 1000)
            } catch (_: RuntimeException) {
                return
            }
        }
    }
}
