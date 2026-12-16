package com.flipanddown.app.service

import android.content.Context
import androidx.work.*
import com.flipanddown.app.R
import com.flipanddown.app.data.*
import com.flipanddown.app.domain.streak
import java.time.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

fun schedule(context: Context, o: Options, followUp: Boolean = false) {
    val manager = WorkManager.getInstance(context)
    if (!o.enabled("reminder", false)) {
        manager.cancelUniqueWork("daily")
        return
    }
    val now = ZonedDateTime.now()
    val minutes = o.int("time", 540)
    val target = now.withHour(minutes / 60).withMinute(minutes % 60).withSecond(0).withNano(0)
    val next = if (target > now) target else target.plusDays(1)
    val request =
        OneTimeWorkRequestBuilder<Reminder>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
    manager.enqueueUniqueWork(
        "daily",
        if (followUp) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE,
        request,
    )
}

class Reminder(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        val o = PreferencesStore(c).options.first()
        if (o.enabled("reminder", false)) {
            val alerts = Alerts(c)
            val rows =
                dagger.hilt.android.EntryPointAccessors.fromApplication(
                        c,
                        ReminderAccess::class.java,
                    )
                    .sessions()
                    .sessions
                    .first()
            val text = c.getString(R.string.reminder_body, streak(rows, o.threshold).current)
            if (alerts.manager.areNotificationsEnabled())
                alerts.manager.notify(
                    5,
                    alerts
                        .base("reminders")
                        .setContentTitle(c.getString(R.string.app_name))
                        .setContentText(text)
                        .build(),
                )
            schedule(c, o, true)
        }
        return Result.success()
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface ReminderAccess {
    fun sessions(): SessionRepository
}
