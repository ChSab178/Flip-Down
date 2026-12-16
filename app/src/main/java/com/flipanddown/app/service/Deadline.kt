package com.flipanddown.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.flipanddown.app.MainActivity
import com.flipanddown.app.domain.Phase
import com.flipanddown.app.domain.Timer
import kotlinx.coroutines.channels.Channel

/**
 * A wake-up hint if the firmware suspends our normal coroutine despite the CPU lock. The alarm
 * never decides the outcome. The service rechecks the clock and call mode.
 */
class Deadline : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ticks.trySend(Unit)
    }

    companion object {
        val ticks = Channel<Unit>(Channel.CONFLATED)

        fun update(context: Context, timer: Timer? = null) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val event =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(context, Deadline::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            if (timer == null || timer.call) {
                alarms.cancel(event)
                return
            }
            val left = if (timer.phase == Phase.Running) timer.plan - timer.focus else timer.window
            val end = SystemClock.elapsedRealtime() + left
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                try {
                    // Expose the user's timer to Android's next-alarm UI, including while idle.
                    if (timer.phase == Phase.Running) {
                        val open =
                            PendingIntent.getActivity(
                                context,
                                10,
                                Intent(context, MainActivity::class.java),
                                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                            )
                        alarms.setAlarmClock(
                            AlarmManager.AlarmClockInfo(System.currentTimeMillis() + left, open),
                            event,
                        )
                        return
                    }
                    alarms.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        end,
                        event,
                    )
                    return
                } catch (_: SecurityException) {
                    /* Access may be revoked between check and schedule. */
                }
            }
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, end, event)
        }
    }
}
