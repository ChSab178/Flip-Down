package com.flipanddown.app.ui.insights

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource as plural
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flipanddown.app.R
import com.flipanddown.app.domain.*
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Rule
import com.flipanddown.app.ui.components.Section
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.duration
import com.flipanddown.app.ui.state.Dashboard
import java.time.*
import java.time.format.*

class InsightsModel(private val saved: SavedStateHandle) : ViewModel() {
    var period by mutableIntStateOf(saved["period"] ?: 0)
        private set

    fun select(i: Int) {
        period = i
        saved["period"] = i
    }

    fun metrics(d: Dashboard): Metrics {
        val date = d.date
        val monday = date.with(DayOfWeek.MONDAY)
        val start =
            when (period) {
                0 -> monday
                1 -> date.withDayOfMonth(1)
                2 -> date.withDayOfYear(1)
                else -> d.totals.keys.minOrNull() ?: date
            }
        val rows = d.rows.filter { it.day(d.zone) in start..date }
        val days = (0L..maxOf(6, date.toEpochDay() - start.toEpochDay())).map { start.plusDays(it) }
        val weeks = (0L..83L).map { monday.minusWeeks(11).plusDays(it) }
        return Metrics(rows, days, weeks)
    }
}

data class Metrics(val rows: List<Session>, val days: List<LocalDate>, val weeks: List<LocalDate>) {
    val total = rows.sumOf { it.focusedDurationMs }
    val completed = rows.count { it.status == Status.COMPLETED }
    val rate = 100 * completed / maxOf(1, completed + rows.count { it.status == Status.FAILED })
    val average = total / rows.size.coerceAtLeast(1)
    val longest = rows.maxOfOrNull { it.focusedDurationMs } ?: 0
    val flips = rows.sumOf { it.flipUpCount }
}

@Composable
fun Insights(d: Dashboard, vm: InsightsModel = viewModel()) {
    val m = remember(d, vm.period) { vm.metrics(d) }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(m) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(500))
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    ) {
        item {
            Label(str(R.string.insights), size = 27, bold = true)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(R.string.week, R.string.month, R.string.year, R.string.all_time)
                    .forEachIndexed { i, id ->
                        Link(str(id), selected = i == vm.period) { vm.select(i) }
                    }
            }
            Rule()
            val labels =
                listOf(
                    R.string.total,
                    R.string.today,
                    R.string.streak,
                    R.string.completed,
                    R.string.success_rate,
                    R.string.flips,
                    R.string.average,
                    R.string.longest,
                    R.string.best,
                )
            val values =
                listOf(
                    duration(m.total),
                    duration(d.totals[d.date] ?: 0),
                    plural(R.plurals.days, d.streak.current, d.streak.current),
                    m.completed.toString(),
                    str(R.string.rate, m.rate),
                    m.flips.toString(),
                    duration(m.average),
                    duration(m.longest),
                    plural(R.plurals.days, d.streak.best, d.streak.best),
                )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val count =
                    (maxWidth.value /
                            (90 * androidx.compose.ui.platform.LocalDensity.current.fontScale))
                        .toInt()
                        .coerceIn(1, 3)
                Column {
                    values.indices.chunked(count).forEach { indices ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            indices.forEachIndexed { col, i ->
                                if (col != 0)
                                    VerticalDivider(
                                        Modifier.height(42.dp),
                                        color = colors.surfaceVariant,
                                    )
                                Column(
                                    Modifier.weight(1f)
                                        .padding(start = if (col == 0) 0.dp else 10.dp)
                                ) {
                                    Label(str(labels[i]), size = 11, muted = true)
                                    Label(values[i], size = 19, bold = true)
                                }
                            }
                        }
                        Rule()
                    }
                }
            }
            val active = m.days.count { (d.totals[it] ?: 0) > 0 }.coerceAtLeast(1)
            Section(str(R.string.daily), str(R.string.average_day, m.total / 60000 / active))
            Bars(m.days, d, anim.value)
            Row(
                Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Label(str(R.string.weeks), size = 15, bold = true, modifier = Modifier.weight(1f))
                Label(str(R.string.low_key), size = 11, muted = true)
                repeat(5) {
                    Box(
                        Modifier.padding(1.dp)
                            .size(9.dp)
                            .background(
                                if (it == 0) colors.surfaceVariant
                                else colors.secondary.copy(alpha = it / 4f),
                                RoundedCornerShape(2.dp),
                            )
                    )
                }
                Label(str(R.string.high_key), size = 11, muted = true)
            }
            Heatmap(m.weeks, d, anim.value)
            Section(str(R.string.recent), plural(R.plurals.count, m.rows.size, m.rows.size))
            if (m.rows.isEmpty()) Label(str(R.string.empty), muted = true)
        }
        items(m.rows, key = { it.id }) { row ->
            val time = Instant.ofEpochMilli(row.endedAt).atZone(d.zone)
            val day =
                when (time.toLocalDate()) {
                    d.date -> str(R.string.today)
                    d.date.minusDays(1) -> str(R.string.yesterday)
                    else -> time.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                }
            Row(
                Modifier.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Label(row.label.ifEmpty { str(R.string.focus) }, size = 15, bold = true)
                    Label(
                        str(
                            R.string.date_time,
                            day,
                            time.format(DateTimeFormatter.ofPattern("h:mm a")),
                        ),
                        size = 12,
                        muted = true,
                    )
                }
                val id =
                    when (row.status) {
                        Status.COMPLETED -> R.string.completed
                        Status.FAILED -> R.string.failed_status
                        Status.INTERRUPTED -> R.string.interrupted_status
                        Status.ABANDONED -> R.string.abandoned
                    }
                Label(
                    str(id),
                    size = 11,
                    modifier =
                        Modifier.background(colors.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(6.dp),
                )
                Label(
                    duration(row.focusedDurationMs),
                    size = 14,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            Rule()
        }
    }
}

@Composable
fun Bars(days: List<LocalDate>, d: Dashboard, progress: Float) {
    val peak = days.maxOf { d.totals[it] ?: 0 }.coerceAtLeast(1)
    val accent = colors.secondary
    val grey = colors.primary.copy(alpha = .15f)
    BoxWithConstraints {
        val width = maxWidth / 7
        val state = rememberLazyListState()
        LaunchedEffect(days) { state.scrollToItem((days.size - 7).coerceAtLeast(0)) }
        LazyRow(state = state) {
            items(days.size) { i ->
                val day = days[i]
                val value = d.totals[day] ?: 0
                val desc = day.toString() + " " + duration(value)
                Column(
                    Modifier.width(width).clearAndSetSemantics { contentDescription = desc },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.height(116.dp).width(19.dp)) {
                        val h =
                            (value.toFloat() / peak * size.height * progress).coerceAtLeast(
                                2.dp.toPx()
                            )
                        drawRoundRect(
                            if (day == d.date) accent else grey,
                            Offset(0f, size.height - h),
                            Size(size.width, h),
                            CornerRadius(4.dp.toPx()),
                        )
                    }
                    Label(
                        day.format(
                            DateTimeFormatter.ofPattern(if (days.size == 7) "EEEEE" else "d MMM")
                        ),
                        size = 11,
                        bold = day == d.date,
                        muted = day != d.date,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun Heatmap(days: List<LocalDate>, d: Dashboard, progress: Float) {
    val accent = colors.secondary
    val blank = colors.surfaceVariant
    val activeDays = days.count { (d.totals[it] ?: 0) > 0 }
    val desc = plural(R.plurals.heat_description, activeDays, activeDays)
    Canvas(Modifier.fillMaxWidth().aspectRatio(12f / 7).semantics { contentDescription = desc }) {
        val step = size.width / 12
        val gap = 2.dp.toPx()
        days.forEachIndexed { i, day ->
            if (day <= d.date) {
                val amount = (d.totals[day] ?: 0) / (d.options.goal * 60000f)
                drawRoundRect(
                    if (amount == 0f) blank
                    else accent.copy(alpha = amount.coerceIn(.23f, 1f) * progress),
                    Offset(i / 7 * step, i % 7 * step),
                    Size(step - gap, step - gap),
                    CornerRadius(3.dp.toPx()),
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth()) {
        repeat(12) { i ->
            val month = days[i * 7].month
            Label(
                if (i == 0 || days[(i - 1) * 7].month != month)
                    month
                        .getDisplayName(TextStyle.SHORT, LocalLocale.current.platformLocale)
                        .take(3)
                else "",
                size = 10,
                muted = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
