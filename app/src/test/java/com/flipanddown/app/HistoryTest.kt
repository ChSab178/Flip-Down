package com.flipanddown.app

import com.flipanddown.app.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class HistoryTest {
    private val zone = ZoneId.of("America/New_York")
    private val today = LocalDate.of(2026, 3, 10)

    private fun row(ago: Long, status: Status = Status.COMPLETED) =
        Session(
            "$ago",
            0,
            today.minusDays(ago).atStartOfDay(zone).toInstant().toEpochMilli(),
            600000,
            600000,
            status,
            0,
            "",
        )

    @Test
    fun dstAndFailures() {
        val rows = listOf(row(3), row(2), row(1), row(1), row(0, Status.FAILED))
        assertEquals(Streak(3, 3), streak(rows, 10, zone, today))
        assertEquals(Streak(0, 3), streak(rows, 10, zone, today.plusDays(1)))
        assertEquals(Streak(0, 0), streak(rows, 11, zone, today))
        assertEquals(Streak(4, 4), streak(rows + row(0), 10, zone, today))
    }
}
