package com.flipanddown.app.ui.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.Confirm
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Panel
import com.flipanddown.app.ui.components.colors

@Composable
fun LabelPicker(
    labels: List<String>,
    customStart: Int,
    index: Int,
    close: () -> Unit,
    choose: (String) -> Unit,
    remove: (String) -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    deleting?.let { name ->
        Confirm(
            str(R.string.delete_label, name),
            str(R.string.delete_note),
            str(R.string.remove),
            { deleting = null },
        ) {
            remove(name)
            deleting = null
        }
    }

    Panel({ if (adding) adding = false else close() }) {
        if (adding) {
            Label(str(R.string.custom_label), size = 22, bold = true)
            val valid = validLabel(input, labels)
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            OutlinedTextField(
                input,
                { if (it.length <= 32 && it.none { ch -> ch.isISOControl() }) input = it },
                Modifier.fillMaxWidth().padding(vertical = 16.dp).focusRequester(focus),
                label = { Label(str(R.string.label_name)) },
                placeholder = { Label(str(R.string.label_example), muted = true) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                supportingText = {
                    Label(
                        if (input.isNotBlank() && !valid) str(R.string.duplicate_label)
                        else "${input.length}/32",
                        size = 13,
                    )
                },
                keyboardOptions =
                    androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                keyboardActions =
                    androidx.compose.foundation.text.KeyboardActions(
                        onDone = { if (valid) choose(input.trim()) }
                    ),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
            Action(str(R.string.save_label), Modifier.fillMaxWidth(), valid) {
                choose(input.trim())
            }
            Link(str(R.string.cancel)) { adding = false }
            return@Panel
        }

        Label(
            str(R.string.label_title),
            size = 21,
            bold = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        )

        Link(
            "+  " + str(R.string.custom_label),
            Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(14.dp)),
            true,
        ) {
            adding = true
        }
        Spacer(Modifier.height(8.dp))
        labels.forEachIndexed { i, id ->
            val active = i == index
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (active) colors.secondary.copy(alpha = .13f) else Color.Transparent
                    )
                    .clickable { choose(id) }
                    .semantics { selected = active }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).background(colors.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    SessionIcon(
                        when {
                            i == labels.lastIndex -> 5
                            i >= customStart -> 6
                            else -> i
                        },
                        if (active) colors.secondary else colors.primary,
                    )
                }
                Label(
                    id,
                    size = 16,
                    bold = active,
                    modifier = Modifier.weight(1f).padding(start = 14.dp),
                )
                if (active) Label("✓", size = 21, bold = true, color = colors.secondary)
                if (i in customStart until labels.lastIndex) {
                    val desc = str(R.string.remove_label, id)
                    Link("×", Modifier.semantics { contentDescription = desc }) { deleting = id }
                }
            }
        }
        Link(str(R.string.cancel), Modifier.fillMaxWidth().padding(top = 8.dp), click = close)
    }
}

@Composable
private fun SessionIcon(index: Int, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val stroke =
            Stroke(
                1.65f * u,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            )
        fun lines(vararg values: Int) {
            val path = Path()
            path.moveTo(values[0] * u, values[1] * u)
            for (k in 2 until values.size step 2) path.lineTo(values[k] * u, values[k + 1] * u)
            drawPath(path, color, style = stroke)
        }
        when (index) {
            0 -> {
                drawCircle(color, 9 * u, style = stroke)
                drawCircle(color, 5 * u, style = stroke)
                drawCircle(color, 1.5f * u)
            }
            1 -> {
                lines(2, 9, 12, 4, 22, 9, 12, 14, 2, 9, 2, 16)
                lines(6, 12, 6, 17, 12, 20, 18, 17, 18, 12)
            }
            2 -> {
                lines(
                    12,
                    7,
                    7,
                    5,
                    2,
                    5,
                    2,
                    18,
                    7,
                    18,
                    12,
                    20,
                    17,
                    18,
                    22,
                    18,
                    22,
                    5,
                    17,
                    5,
                    12,
                    7,
                    12,
                    20,
                )
            }
            3 -> {
                lines(3, 21, 4, 16, 17, 3, 21, 7, 8, 20, 3, 21)
                lines(14, 6, 18, 10)
            }
            4 -> {
                lines(3, 7, 21, 7, 21, 20, 3, 20, 3, 7)
                lines(8, 7, 8, 4, 16, 4, 16, 7)
                lines(3, 12, 12, 14, 21, 12)
                lines(12, 13, 12, 16)
            }
            in 6..Int.MAX_VALUE -> {
                lines(3, 4, 13, 4, 22, 13, 13, 22, 3, 12, 3, 4)
                drawCircle(color, 1.5f * u, Offset(8 * u, 9 * u))
            }
            else -> {
                drawCircle(color, 9 * u, style = stroke)
                lines(6, 18, 18, 6)
            }
        }
    }
}

fun validLabel(name: String, labels: List<String>) =
    name.isNotBlank() &&
        name.length <= 32 &&
        name.none { it.isISOControl() || it == '\u2028' || it == '\u2029' } &&
        labels.none { it.equals(name.trim(), true) }

internal fun focusLabels(builtIns: List<String>, custom: List<String>, none: String) =
    builtIns + custom + none

internal fun selectedIndex(labels: List<String>, selection: String?) =
    labels.indexOf(selection).takeIf { it >= 0 } ?: labels.lastIndex
