package com.flipanddown.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.flipanddown.app.domain.Phase
import com.flipanddown.app.domain.Status
import com.flipanddown.app.service.FocusSessionService
import com.flipanddown.app.service.ReminderAccess
import dagger.hilt.android.EntryPointAccessors
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServiceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val repository by lazy {
        EntryPointAccessors.fromApplication(context, ReminderAccess::class.java).sessions()
    }

    private fun command(action: String) =
        Intent(context, FocusSessionService::class.java).setAction(action)

    private suspend fun awaitPhase(phase: Phase, limit: Long = 5000L) =
        withTimeout(limit) { repository.timer.first { it.phase == phase } }

    @Test
    fun missedArmingDoesNotWriteHistory() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val before = runBlocking { repository.sessions.first() }
            scenario.onActivity {
                it.startForegroundService(command("start").putExtra("minutes", 37))
            }
            runBlocking {
                awaitPhase(Phase.Arming)
                context.startService(command("up"))
                val result = awaitPhase(Phase.NotStarted, 13000)
                assertEquals(37 * 60000L, result.plan)
                assertEquals(before, repository.sessions.first())
                repository.publish(com.flipanddown.app.domain.Timer())
            }
        }
    }

    @Test fun warningRecoveryAndTaskRemoval() = fullSession(removeTask = true)

    @Test fun foregroundWarningAndCompletion() = fullSession(removeTask = false)

    private fun fullSession(removeTask: Boolean) {
        val marker = UUID.randomUUID().toString()
        check(!context.getSharedPreferences("active", Context.MODE_PRIVATE).contains("id"))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.startForegroundService(
                    command("start").putExtra("minutes", 1).putExtra("label", marker)
                )
            }
            runBlocking {
                awaitPhase(Phase.Arming)
                context.startService(command("down"))
                awaitPhase(Phase.Running)
                delay(1200)
                context.startService(command("up"))
                val warning = awaitPhase(Phase.Warning)
                delay(1300)
                val alerts = context.getSystemService(android.app.NotificationManager::class.java)
                assertFalse(alerts.activeNotifications.any { it.id == 2 })
                assertEquals(warning.focus, repository.timer.value.focus)
                assertTrue(repository.timer.value.window < warning.window)
                context.startService(command("down"))
                assertEquals(1, awaitPhase(Phase.Running).flips)
                if (removeTask) scenario.onActivity { it.finishAndRemoveTask() }
                delay(4000)
                assertTrue(repository.timer.value.focus > warning.focus + 3000L)
                try {
                    val completed = awaitPhase(Phase.Completed, 70000L)
                    assertEquals(60000L, completed.focus)
                    val row = repository.sessions.first().single { it.label == marker }
                    assertEquals(Status.COMPLETED, row.status)
                    assertEquals(60000L, row.focusedDurationMs)
                    assertEquals(1, row.flipUpCount)
                    assertTrue(
                        "Completion deferred by firmware",
                        row.endedAt - row.startedAt < 68000L,
                    )
                } finally {
                    withContext(NonCancellable) {
                        withTimeoutOrNull(10000L) {
                            val row =
                                repository.sessions
                                    .first { rows -> rows.any { it.label == marker } }
                                    .single { it.label == marker }
                            removeTestSession(row.id, marker)
                        }
                    }
                }
            }
        }
    }

    // Opt in because this test locks the physical device and removes the app task.
    @Test
    fun fiveMinutesScreenOffWithoutTask() {
        org.junit.Assume.assumeTrue(
            InstrumentationRegistry.getArguments().getString("screenOff") == "true"
        )
        val marker = UUID.randomUUID().toString()
        val power = context.getSystemService(PowerManager::class.java)
        val activities = context.getSystemService(ActivityManager::class.java)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val plan = 300_000L
        check(!context.getSharedPreferences("active", Context.MODE_PRIVATE).contains("id"))
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.startForegroundService(
                    command("start").putExtra("minutes", 5).putExtra("label", marker)
                )
            }
            runBlocking {
                awaitPhase(Phase.Arming)
                context.startService(command("down"))
                val first = awaitPhase(Phase.Running)
                val start = SystemClock.elapsedRealtime() - first.focus
                scenario.onActivity { it.finishAndRemoveTask() }
                android.os.ParcelFileDescriptor.AutoCloseInputStream(
                        instrumentation.uiAutomation.executeShellCommand(
                            "input keyevent KEYCODE_SLEEP"
                        )
                    )
                    .use { check(it.readBytes().isEmpty()) { "Could not switch off the display" } }
                var samples = 0
                var previous = 0L
                var largestGap = 0L
                var lastSample = start
                var disturbed = false
                val completed =
                    withTimeout(plan + 15000) {
                        repository.timer.first { state ->
                            val now = SystemClock.elapsedRealtime()
                            largestGap = maxOf(largestGap, now - lastSample)
                            lastSample = now
                            if (now - start >= 3000 && now - start >= (samples + 1) * 5000L) {
                                val absent = activities.appTasks.isEmpty()
                                val screenOff = !power.isInteractive
                                if (!absent || !screenOff || state.focus <= previous)
                                    disturbed = true
                                previous = state.focus
                                samples++
                                Log.i(
                                    "FlipTiming",
                                    "sample=$samples focusMs=$previous screenOff=$screenOff taskAbsent=$absent",
                                )
                            }
                            !state.active
                        }
                    }
                val elapsed = SystemClock.elapsedRealtime() - start
                val row = repository.sessions.first().single { it.label == marker }
                try {
                    Log.i(
                        "FlipTiming",
                        "elapsedMs=$elapsed focusMs=${row.focusedDurationMs} largestGapMs=$largestGap samples=$samples status=${row.status}",
                    )
                    assertEquals(Phase.Completed, completed.phase)
                    assertEquals(Status.COMPLETED, row.status)
                    assertEquals(plan, row.focusedDurationMs)
                    assertEquals(0, row.flipUpCount)
                    assertFalse("Display on, task present or focus stalled", disturbed)
                    assertTrue(samples >= 59)
                    assertTrue("Gap between service updates: $largestGap ms", largestGap < 3000)
                    assertTrue("Completion after $elapsed ms", elapsed in plan - 200..plan + 2000)
                } finally {
                    removeTestSession(row.id, marker)
                }
            }
        }
    }

    private fun removeTestSession(id: String, marker: String) {
        context.openOrCreateDatabase("history.db", Context.MODE_PRIVATE, null).use { db ->
            db.delete("Session", "id = ? AND label = ?", arrayOf(id, marker))
        }
    }
}
