package com.flipanddown.app.ui.theme

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Panel
import com.flipanddown.app.ui.components.Rule
import com.flipanddown.app.ui.components.colors
import kotlin.math.roundToInt

@Composable
fun Accent(index: Int, custom: Int, select: (Int) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Label(str(R.string.accent))
        accents.values.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { preset ->
                    val i = preset.id
                    val name = str(preset.name)
                    Box(
                        Modifier.size(48.dp)
                            .semantics {
                                contentDescription = name
                                selected = i == index
                            }
                            .clickable { select(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(34.dp)
                                .then(
                                    if (i == index)
                                        Modifier.border(2.dp, colors.primary, CircleShape)
                                    else Modifier
                                )
                                .padding(5.dp)
                                .background(preset.color, CircleShape)
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable { editing = true }
                .semantics { selected = index < 0 },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val rainbow = remember {
                androidx.compose.ui.graphics.Brush.sweepGradient(
                    (0..6).map { Color.hsv(it * 60f, .75f, .92f) }
                )
            }
            Box(
                Modifier.size(26.dp)
                    .background(rainbow, CircleShape)
                    .padding(4.dp)
                    .background(if (index < 0) colors.secondary else colors.background, CircleShape)
            )
            Label(
                str(R.string.custom_accent),
                modifier = Modifier.padding(start = 10.dp),
                bold = index < 0,
            )
        }
        Rule()
    }
    if (editing)
        Panel({ editing = false }) {
            var input by rememberSaveable {
                mutableStateOf("#%06X".format(accentColor(custom).toArgb() and 0xffffff))
            }
            val value = parseAccent(input)
            var lastValid by rememberSaveable { mutableIntStateOf(accentColor(custom).toArgb()) }
            var advanced by rememberSaveable { mutableStateOf(false) }
            var hsv by rememberSaveable { mutableStateOf(toHsv(lastValid)) }
            fun fromCode(argb: Int) {
                lastValid = argb
                hsv = toHsv(argb)
            }
            val preview = visibleAccent(lastValid, colors.background, colors.onBackground)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label(
                    str(R.string.custom_accent),
                    size = 21,
                    bold = true,
                    modifier = Modifier.weight(1f),
                )
                val description = str(R.string.preview_accent)
                Box(
                    Modifier.size(44.dp).border(5.dp, preview, CircleShape).semantics {
                        contentDescription = description
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            ColorPicker(hsv[0], hsv[1], hsv[2]) { h, s, v ->
                hsv = floatArrayOf(h, s, v)
                lastValid = Color.hsv(h, s, v).toArgb()
                input = "#%06X".format(lastValid and 0xffffff)
            }
            Label(str(R.string.pick_tip), size = 13, muted = true, center = true)
            Link(str(if (advanced) R.string.hide_controls else R.string.fine_tune)) {
                advanced = !advanced
                if (!advanced) input = "#%06X".format(lastValid and 0xffffff)
            }
            if (advanced) {
                OutlinedTextField(
                    input,
                    { text ->
                        if (text.length <= 9) {
                            input = text
                            parseAccent(text)?.let { fromCode(it) }
                        }
                    },
                    singleLine = true,
                    label = { Label(str(R.string.hex_color)) },
                    supportingText = { Label(str(R.string.hex_hint), size = 13) },
                    isError = value == null,
                    trailingIcon = {
                        if (value != null)
                            Box(
                                Modifier.size(24.dp)
                                    .background(
                                        visibleAccent(
                                            value,
                                            colors.background,
                                            colors.onBackground,
                                        ),
                                        CircleShape,
                                    )
                            )
                    },
                )
                listOf(R.string.red_channel, R.string.green_channel, R.string.blue_channel)
                    .forEachIndexed { i, name ->
                        val shift = 16 - i * 8
                        val channel = (lastValid ushr shift) and 255
                        val title = str(name)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Label(title, size = 14, modifier = Modifier.width(62.dp))
                            val slider = remember { SliderState(channel.toFloat(), 0, 0f..255f) }
                            slider.value = channel.toFloat()
                            Slider(
                                slider,
                                { next ->
                                    fromCode(replaceChannel(lastValid, shift, next.roundToInt()))
                                    input = "#%06X".format(lastValid and 0xffffff)
                                },
                                modifier =
                                    Modifier.weight(1f).semantics { contentDescription = title },
                            )
                            Label(
                                channel.toString(),
                                size = 14,
                                modifier = Modifier.width(36.dp),
                                center = true,
                            )
                        }
                    }
            }
            Action(str(R.string.use_color), Modifier.fillMaxWidth(), value != null) {
                value?.let(select)
                editing = false
            }
            Link(str(R.string.cancel)) { editing = false }
        }
}

private fun toHsv(argb: Int) = FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
