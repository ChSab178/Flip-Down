package com.flipanddown.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flipanddown.app.R
import com.flipanddown.app.data.Options
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.BatteryGuide
import com.flipanddown.app.ui.components.Dial
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Line
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Rule
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.duration
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.state.clock
import com.flipanddown.app.ui.theme.Accent
import com.flipanddown.app.ui.theme.ThemePicker

class WelcomeModel(private val saved: SavedStateHandle) : ViewModel() {
    var page by mutableIntStateOf(saved["page"] ?: 0)
        private set

    fun go(n: Int) {
        page = n
        saved["page"] = n
    }
}

@Composable
fun Welcome(
    o: Options,
    app: AppModel,
    notify: () -> Unit,
    allowed: Boolean,
    vm: WelcomeModel = viewModel(),
) {
    val page = vm.page

    BackHandler(page > 0) { vm.go(page - 1) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Label(str(R.string.app_name), size = 17, bold = true, modifier = Modifier.weight(1f))
            if (page < 2) Link(str(R.string.skip)) { vm.go(2) }
        }
        key(page) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Dial(
                        if (page == 1) o.goal.toString() else clock(o.duration * 60000L),
                        str(listOf(R.string.focus, R.string.daily_min, R.string.per_session)[page]),
                        when (page) {
                            0 -> .72f
                            1 -> o.goal / 240f
                            else -> o.duration / 60f
                        },
                        true,
                        158,
                    )
                }
                Label(
                    str(listOf(R.string.intro, R.string.goal_title, R.string.personal)[page]),
                    size = 25,
                    bold = true,
                    modifier = Modifier.padding(top = 16.dp, bottom = 10.dp),
                )
                Label(
                    str(
                        listOf(R.string.intro_note, R.string.goal_note, R.string.personal_note)[
                            page]
                    ),
                    size = 15,
                    muted = true,
                    modifier = Modifier.padding(bottom = 20.dp),
                )
                when (page) {
                    0 ->
                        listOf(
                                R.string.time to R.string.time_note,
                                R.string.rhythm to R.string.rhythm_note,
                                R.string.private_label to R.string.private_note,
                            )
                            .forEach { (title, note) ->
                                Rule()
                                Row(Modifier.padding(vertical = 14.dp)) {
                                    Label(
                                        str(title),
                                        size = 14,
                                        bold = true,
                                        modifier = Modifier.width(76.dp),
                                    )
                                    Label(str(note), size = 14, muted = true)
                                }
                            }
                    1 ->
                        listOf(
                                R.string.one to R.string.one_note,
                                R.string.two to R.string.two_note,
                                R.string.three to R.string.three_note,
                                R.string.four to R.string.four_note,
                            )
                            .forEachIndexed { i, (title, note) ->
                                val goal = (i + 1) * 60
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable { app.save("goal", goal) }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Label(str(title), size = 15, bold = o.goal == goal)
                                        Label(str(note), size = 14, muted = true)
                                    }
                                    RadioButton(
                                        o.goal == goal,
                                        null,
                                        colors =
                                            RadioButtonDefaults.colors(
                                                selectedColor = colors.secondary
                                            ),
                                    )
                                }
                                Rule()
                            }
                    else -> {
                        Label(str(R.string.length), size = 14, muted = true)
                        FlowRow(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            maxItemsInEachRow =
                                if (
                                    androidx.compose.ui.platform.LocalDensity.current.fontScale >
                                        1.25f
                                )
                                    2
                                else 4,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 25, 45, 60).forEach { n ->
                                val active = n == o.duration
                                Surface(
                                    onClick = { app.save("duration", n) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) colors.primary else colors.surfaceVariant,
                                    contentColor = if (active) colors.onPrimary else colors.primary,
                                ) {
                                    Label(
                                        str(R.string.time_m, n),
                                        size = 16,
                                        bold = true,
                                        center = true,
                                        modifier = Modifier.padding(vertical = 16.dp),
                                    )
                                }
                            }
                        }
                        ThemePicker(o.int("theme")) { app.save("theme", it) }
                        Accent(o.int("accent"), o.int("customAccent", o.int("accent"))) {
                            app.save("accent", it)
                        }
                        Line(str(R.string.notifications), str(R.string.notifications_note)) {
                            if (allowed) Label(str(R.string.on), size = 13, muted = true)
                            else
                                Link(
                                    str(R.string.allow),
                                    Modifier.widthIn(max = 110.dp),
                                    true,
                                    notify,
                                )
                        }
                        BatteryGuide()
                    }
                }
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    Box(
                        Modifier.padding(end = 5.dp)
                            .size(if (page == i) 28.dp else 10.dp, 3.dp)
                            .background(
                                if (page == i) colors.primary
                                else colors.outline.copy(alpha = .25f),
                                CircleShape,
                            )
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (page > 0)
                Link(str(R.string.back), Modifier.padding(end = 12.dp)) { vm.go(page - 1) }
            Action(str(listOf(R.string.get_started, R.string.next, R.string.start_focus)[page])) {
                if (page == 2) {
                    if (!allowed && !app.preferencesRequested) notify()
                    app.save("onboarded", true)
                } else vm.go(page + 1)
            }
        }
    }
}
