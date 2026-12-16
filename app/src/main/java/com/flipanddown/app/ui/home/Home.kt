package com.flipanddown.app.ui.home

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flipanddown.app.R
import com.flipanddown.app.domain.*
import com.flipanddown.app.domain.Phase.*
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.Dial
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.duration
import com.flipanddown.app.ui.state.AppModel
import com.flipanddown.app.ui.state.Dashboard
import com.flipanddown.app.ui.state.clock
import com.flipanddown.app.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter

class HomeModel(private val saved: SavedStateHandle) : ViewModel() {
    var minutes by mutableIntStateOf(saved["minutes"] ?: 0)
        private set

    fun syncDefault(n: Int) {
        val last = saved.get<Int>("previousDefault")
        if (last != null && last != n) select(n)
        saved["previousDefault"] = n
    }

    fun select(n: Int) {
        minutes = n
        saved["minutes"] = n
    }
}

@Composable
fun Home(data: Dashboard, app: AppModel, vm: HomeModel = viewModel()) {
    val o = data.options
    LaunchedEffect(o.duration) { vm.syncDefault(o.duration) }
    val minutes = vm.minutes.takeIf { it > 0 } ?: o.duration
    var edit by rememberSaveable { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var selectedLabel by rememberSaveable { mutableStateOf<String?>(null) }
    val labels =
        listOf(
            R.string.deep,
            R.string.study,
            R.string.reading,
            R.string.writing,
            R.string.work,
        )
    val choices = focusLabels(labels.map { str(it) }, o.customLabels, str(R.string.none))
    val index = selectedIndex(choices, selectedLabel)
    val label = choices[index]
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        val width = maxWidth
        val narrow = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.15f
        val compact = height < 620.dp
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .heightIn(min = height)
                .padding(horizontal = if (narrow) 14.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Label(
                    str(R.string.app_name),
                    size = 17,
                    bold = true,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Label(
                    data.date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    size = 13,
                    muted = true,
                )
            }
            Spacer(Modifier.height(if (compact) 12.dp else 28.dp))
            Column(Modifier.align(Alignment.Start)) {
                Label(str(R.string.focus), size = 15, bold = true)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.size(42.dp, 2.dp).background(colors.primary))
            }
            Spacer(Modifier.height((height * .055f).coerceIn(20.dp, 55.dp)))
            Dial(
                clock(minutes * 60000L),
                str(R.string.minutes, minutes),
                diameter =
                    minOf(
                        (width.value - 36).toInt(),
                        if (compact) 196 else if (height > 760.dp) 264 else 230,
                    ),
            ) {
                Box {
                    Box(
                        Modifier.heightIn(min = 48.dp).clickable { expanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            str(R.string.session_label, label),
                            fontFamily = face,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            color = colors.primary.copy(alpha = .7f),
                            modifier = Modifier.widthIn(max = 142.dp),
                        )
                    }
                    if (expanded)
                        LabelPicker(
                            choices,
                            labels.size,
                            index,
                            { expanded = false },
                            choose = { name ->
                                selectedLabel = name
                                if (name !in choices)
                                    app.save("labels", (o.customLabels + name).joinToString("\n"))
                                expanded = false
                            },
                            remove = { name ->
                                if (selectedLabel == name) selectedLabel = null
                                app.save("labels", (o.customLabels - name).joinToString("\n"))
                            },
                        )
                }
            }
            Spacer(Modifier.height((height * .035f).coerceAtLeast(12.dp)))
            Box(
                Modifier.fillMaxWidth().heightIn(min = if (compact) 64.dp else 92.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (edit)
                    DurationEditor(minutes, { edit = false }) {
                        vm.select(it)
                        edit = false
                    }
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    o.presets.forEach { n ->
                        Box(contentAlignment = Alignment.BottomCenter) {
                            Link(n.toString(), selected = minutes == n) { vm.select(n) }
                            if (minutes == n)
                                Box(
                                    Modifier.padding(bottom = 5.dp)
                                        .size(4.dp)
                                        .background(colors.secondary, CircleShape)
                                )
                        }
                    }
                    Link(
                        str(R.string.custom),
                        Modifier.padding(horizontal = 4.dp),
                        minutes !in o.presets,
                    ) {
                        edit = true
                    }
                }
            }
            Action(str(R.string.start), Modifier.fillMaxWidth(), !edit) {
                app.start(minutes, if (index == choices.lastIndex) "" else label)
            }
            Spacer(Modifier.weight(1f))
            Label(
                str(R.string.today_total, data.today, o.goal, data.streak.current),
                size = 13,
                muted = true,
                modifier = Modifier.padding(vertical = 24.dp),
                center = true,
            )
        }
    }
}
