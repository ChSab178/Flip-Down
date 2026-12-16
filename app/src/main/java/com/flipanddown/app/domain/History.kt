package com.flipanddown.app.domain

import androidx.room.*
import java.time.*

enum class Status {
    COMPLETED,
    FAILED,
    ABANDONED,
    INTERRUPTED,
}

@Entity
data class Session(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val endedAt: Long,
    val plannedDurationMs: Long,
    val focusedDurationMs: Long,
    val status: Status,
    val flipUpCount: Int,
    val label: String,
) {
    fun day(zone: ZoneId) = Instant.ofEpochMilli(endedAt).atZone(zone).toLocalDate()
}

data class Streak(val current: Int, val best: Int)

fun streak(
    rows: List<Session>,
    minimum: Int = 10,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
): Streak {
    val days =
        rows
            .filter { it.status == Status.COMPLETED && it.focusedDurationMs >= minimum * 60000L }
            .map { it.day(zone) }
            .filter { it <= today }
            .toSortedSet()
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for (day in days) {
        run = if (previous?.plusDays(1) == day) run + 1 else 1
        best = maxOf(best, run)
        previous = day
    }
    return Streak(if (previous == today || previous == today.minusDays(1)) run else 0, best)
}
