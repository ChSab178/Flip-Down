package com.flipanddown.app.ui.session

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.pluralStringResource as plural
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import com.flipanddown.app.R
import com.flipanddown.app.domain.*
import com.flipanddown.app.domain.Phase.*
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.Dial
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Panel
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.state.Dashboard
import com.flipanddown.app.ui.state.clock
import com.flipanddown.app.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter

@Composable
fun SessionScreen(
    s: Timer,
    data: Dashboard,
    app: AppModel,
    requestQuit: Boolean,
    consumed: () -> Unit,
) {
    val warning = s.phase == Warning
    var confirm by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(requestQuit, s.phase) {
        if (requestQuit) {
            confirm = s.active
            consumed()
        }
        if (!s.active) confirm = false
    }
    val title =
        when (s.phase) {
            NotStarted -> R.string.cancelled
            Arming -> R.string.arming
            Running -> R.string.running
            Warning -> R.string.warning
            Completed -> R.string.finished
            Interrupted -> R.string.interrupted
            else -> R.string.failed
        }
    Surface(
        Modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground,
    ) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Label(
                str(title),
                size = 28,
                bold = true,
                center = true,
                color = if (warning) colors.error else colors.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(28.dp))
            when (s.phase) {
                NotStarted -> {
                    Dial(clock(s.plan), str(R.string.focus), diameter = 178)
                    Label(
                        str(R.string.why_not_started),
                        size = 17,
                        center = true,
                        modifier = Modifier.padding(vertical = 22.dp),
                    )
                    Label(str(R.string.no_penalty), size = 14, muted = true, center = true)
                    Spacer(Modifier.height(32.dp))
                    Action(str(R.string.retry), Modifier.fillMaxWidth()) { app.retry() }
                    Link(str(R.string.back), Modifier.fillMaxWidth()) { app.dismiss() }
                }
                Running ->
                    Dial(
                        clock(s.plan - s.focus),
                        str(
                            R.string.until,
                            LocalTime.now()
                                .plusNanos((s.plan - s.focus) * 1000000)
                                .format(DateTimeFormatter.ofPattern("h:mm a")),
                        ),
                        1f - s.focus.toFloat() / s.plan,
                        true,
                        260,
                    )
                Arming,
                Warning -> {
                    val duration =
                        data.options.int(if (warning) "warn" else "arm", 10).coerceAtLeast(1)
                    val announcement =
                        plural(R.plurals.countdown_accessibility, s.seconds, s.seconds)
                    Box(
                        Modifier.size(196.dp).clearAndSetSemantics {
                            if (
                                !s.call &&
                                    (s.seconds == duration || s.seconds == 5 || s.seconds <= 3)
                            )
                                liveRegion = LiveRegionMode.Polite
                            contentDescription = announcement
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            progress = { (s.window / (duration * 1000f)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxSize(),
                            color = if (warning) colors.error else colors.secondary,
                            trackColor = colors.surfaceVariant,
                            strokeWidth = 6.dp,
                        )
                        AnimatedContent(s.seconds, label = "countdown") {
                            Label(it.toString(), size = 72, bold = true)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    if (warning && !s.call)
                        Label(
                            str(R.string.resume_tip),
                            size = 16,
                            center = true,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    Label(
                        if (s.call) str(R.string.call_hold)
                        else str(R.string.remaining, clock(s.plan - s.focus)),
                        size = 18,
                    )
                    if (warning && data.streak.current > 0)
                        Label(
                            str(R.string.protect, data.streak.current),
                            size = 16,
                            bold = true,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    Spacer(Modifier.height(48.dp))
                    Link(str(R.string.give_up), selected = true) { confirm = true }
                }
                else -> {
                    val success = s.phase == Completed
                    var show by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { show = true }
                    AnimatedVisibility(show) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Dial(
                                clock(s.focus),
                                str(R.string.day_streak, data.streak.current),
                                s.focus.toFloat() / s.plan.coerceAtLeast(1),
                                success,
                            )
                            Label(
                                plural(R.plurals.summary, s.flips, clock(s.focus), s.flips),
                                size = 16,
                                bold = true,
                                modifier = Modifier.padding(top = 24.dp),
                            )
                        }
                    }
                    Label(
                        if (success && s.focus < data.options.threshold * 60000L)
                            plural(
                                R.plurals.short_success,
                                data.options.threshold,
                                data.options.threshold,
                            )
                        else
                            str(
                                when {
                                    success -> R.string.good
                                    s.phase == Interrupted -> R.string.interruption
                                    data.streak.current > 0 -> R.string.preserved
                                    else -> R.string.reset_notice
                                }
                            ),
                        size = 15,
                        muted = true,
                        center = true,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    Action(
                        str(if (success) R.string.another else R.string.retry),
                        Modifier.fillMaxWidth(),
                    ) {
                        app.dismiss()
                    }
                }
            }
        }
    }
    if (confirm && s.active)
        Panel({ confirm = false }) {
            Label(str(R.string.confirm_quit), size = 24, bold = true, center = true)
            Label(
                str(R.string.quit_note),
                size = 15,
                muted = true,
                center = true,
                modifier = Modifier.padding(vertical = 18.dp),
            )
            Action(str(R.string.keep_focus), Modifier.fillMaxWidth()) { confirm = false }
            TextButton(
                onClick = {
                    confirm = false
                    app.send("giveUp")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            ) {
                Label(str(R.string.give_up), size = 15, bold = true, color = colors.error)
            }
        }
}
