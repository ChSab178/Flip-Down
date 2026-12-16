package com.flipanddown.app.ui.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.Action
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Panel
import com.flipanddown.app.ui.components.colors

fun keypad(previous: String, key: String, fresh: Boolean): String =
    when (key) {
        "C" -> ""
        "⌫" -> previous.dropLast(1)
        else -> ((if (fresh) "" else previous) + key).trimStart('0').take(3)
    }

@Composable
fun DurationEditor(minutes: Int, cancel: () -> Unit, done: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(minutes.toString()) }
    var fresh by rememberSaveable { mutableStateOf(true) }
    val n = input.toIntOrNull() ?: 0
    fun adjust(d: Int) {
        input = (n + d).coerceIn(1, 240).toString()
        fresh = false
    }
    Panel(cancel) {
        Label(str(R.string.duration_title), size = 21, bold = true)
        Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            val less = str(R.string.less)
            val more = str(R.string.more)
            Link(
                "−",
                Modifier.background(colors.surfaceVariant, CircleShape).semantics {
                    contentDescription = less
                },
                true,
            ) {
                adjust(-1)
            }
            Row(
                Modifier.width(154.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Label(
                    input.ifEmpty { "–" },
                    size = 40,
                    bold = true,
                    color = if (n > 240) colors.error else colors.primary,
                )
                Label(
                    str(R.string.min),
                    size = 16,
                    muted = true,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Link(
                "+",
                Modifier.background(colors.surfaceVariant, CircleShape).semantics {
                    contentDescription = more
                },
                true,
            ) {
                adjust(1)
            }
        }
        Label(
            str(if (n > 240) R.string.preset_error else R.string.minutes_range),
            size = 13,
            color = if (n > 240) colors.error else colors.outline,
        )
        Spacer(Modifier.height(16.dp))
        listOf("123", "456", "789", "C0⌫").forEach { line ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                line.forEach { key ->
                    val name =
                        when (key) {
                            'C' -> str(R.string.clear_input)
                            '⌫' -> str(R.string.erase)
                            else -> key.toString()
                        }
                    Box(
                        Modifier.weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                input = keypad(input, key.toString(), fresh)
                                fresh = false
                            }
                            .semantics { if (!key.isDigit()) contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Label(key.toString(), size = 22, bold = true)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Link(str(R.string.cancel), Modifier.weight(1f), click = cancel)
            Action(str(R.string.done), Modifier.weight(1.5f), n in 1..240) { done(n) }
        }
    }
}
