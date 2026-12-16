package com.flipanddown.app

import com.flipanddown.app.domain.*
import com.flipanddown.app.domain.Phase.*
import org.junit.Assert.*
import org.junit.Test

class TimerTest {
    private var time = 0L
    private val machine = SessionTimer({ time }, Timer(Arming, 60000, window = 10000))

    @Test
    fun activePhasesAreLimitedToArmingRunningAndWarning() {
        val active = Phase.entries.filter { Timer(it).active }
        assertEquals(setOf(Arming, Running, Warning), active.toSet())
    }

    @Test
    fun recoveringJustBeforeTimeoutPreservesFocusTime() {
        machine.step(true)
        time = 4000
        assertEquals(Warning, machine.step(false).phase)
        time += 9999
        assertEquals(1, machine.step(true).flips)
        time += 56000
        assertEquals(Completed, machine.step(true).phase)
    }

    @Test
    fun callPausesTheWarningCountdown() {
        machine.step(true)
        time = 100
        assertEquals(Running, machine.step(false, true).phase)
        machine.step(false)
        time += 30000
        machine.step(false, true)
        time += 90000
        assertEquals(10, machine.step(false).seconds)
        time += 10000
        assertEquals(Failed, machine.step(true).phase)
        assertEquals(100L, machine.state.focus)
    }

    @Test
    fun timeout() {
        time = 10000
        assertEquals(NotStarted, machine.step(true).phase)
    }

    @Test
    fun quit() {
        assertEquals(Failed, machine.step(false, giveUp = true).phase)
    }

    @Test
    fun debounce() {
        val g = OrientationGate()
        val stream = listOf(-9f, -7f, -8f, -8f, -8f, -6f, 0f, 0f)
        val times = listOf(0L, 600, 700, 1399, 1400, 1700, 2000, 2300)
        assertEquals(
            listOf(false, false, false, false, true, true, true, false),
            stream.indices.map { g.sample(stream[it], times[it]) == Orientation.FACE_DOWN },
        )
    }
}
