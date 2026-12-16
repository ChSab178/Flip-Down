package com.flipanddown.app

import com.flipanddown.app.domain.*
import com.flipanddown.app.ui.settings.csv
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class RecoveryTest {
    @Test
    fun delayedWake() {
        var elapsed = 1234L
        val m = SessionTimer({ elapsed }, Timer(Phase.Running, 60000, 7000), last = 234)
        assertEquals(8000L, m.step(true).focus)
        elapsed += 90000
        assertEquals(Phase.Completed, m.step(false).phase)
        assertEquals(60000L, m.state.focus)
    }

    @Test
    fun restoreFrozenWarning() {
        val m = SessionTimer({ 4800L }, Timer(Phase.Warning, 60000, 5000, 6000, 2), last = 1000)
        assertEquals(2200L, m.step(false).window)
        assertEquals(3, m.step(true).flips)
        assertEquals(5000L, m.state.focus)
    }

    @Test
    fun callProtection() {
        var now = 0L
        val m = SessionTimer({ now }, Timer(Phase.Running, 120000))
        now += 10000
        assertEquals(Phase.Running, m.step(false, true).phase)
        now += 20000
        assertEquals(Phase.Warning, m.step(false, false).phase)
        now += 9000
        assertEquals(1, m.step(false).seconds)
        now += 5000
        assertEquals(Phase.Warning, m.step(false, true).phase)
        assertEquals(Phase.Running, m.step(true).phase)
    }

    @Test
    fun sensitivity() {
        val low = OrientationGate(0)
        val high = OrientationGate(2)
        low.sample(-7.9f, 0)
        high.sample(-7.9f, 0)
        assertEquals(Orientation.FACE_UP_OR_LIFTED, low.sample(-7.9f, 700))
        assertEquals(Orientation.FACE_DOWN, high.sample(-7.9f, 700))
    }

    @Test
    fun datesAndQuotes() {
        val end = Instant.parse("2026-11-01T03:00:00Z").toEpochMilli()
        val s =
            Session("one", end - 600000, end, 600000, 600000, Status.COMPLETED, 0, "Read, \"A\"")
        assertEquals(LocalDate.parse("2026-10-31"), s.day(ZoneId.of("America/New_York")))
        assertEquals(LocalDate.parse("2026-11-01"), s.day(ZoneId.of("Asia/Karachi")))
        assertTrue(csv(listOf(s)).contains("\"Read, \"\"A\"\"\""))
    }
}
