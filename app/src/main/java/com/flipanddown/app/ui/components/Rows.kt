package com.flipanddown.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R

@Composable
fun Line(title: String, note: String = "", control: @Composable () -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(vertical = 7.dp)) {
        val stacked =
            maxWidth.value < 260 * androidx.compose.ui.platform.LocalDensity.current.fontScale
        val caption: @Composable (Modifier) -> Unit = { layout ->
            Column(layout.padding(end = 6.dp)) {
                Label(title)
                if (note.isNotEmpty())
                    Label(note, size = 13, muted = true, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (stacked) {
            Column(Modifier.fillMaxWidth()) {
                caption(Modifier.fillMaxWidth())
                control()
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                caption(Modifier.weight(1f))
                control()
            }
        }
    }
    Rule()
}

@Composable
fun duration(ms: Long) =
    when {
        ms >= 3600000 -> str(R.string.time_h, ms / 3600000, ms / 60000 % 60)
        ms in 1..59999 -> str(R.string.time_s, ms / 1000)
        else -> str(R.string.time_m, ms / 60000)
    }

@Composable
fun Section(title: String, note: String = "") {
    Row(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(title, size = 15, bold = true, modifier = Modifier.weight(1f))
        Label(note, size = 13, muted = true)
    }
}
