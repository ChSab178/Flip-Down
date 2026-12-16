package com.flipanddown.app.ui.theme

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.flipanddown.app.R
import com.flipanddown.app.ui.components.Label
import com.flipanddown.app.ui.components.Line
import com.flipanddown.app.ui.components.Link
import com.flipanddown.app.ui.components.Panel
import com.flipanddown.app.ui.components.colors
import com.flipanddown.app.ui.components.open

@Composable
fun ThemePicker(mode: Int, select: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val systemDark = isSystemInDarkTheme()
    Line(str(R.string.theme)) {
        Link(str(themes[mode]?.name ?: R.string.system), selected = true) { open = true }
    }
    if (open)
        Panel({ open = false }) {
            Label(
                str(R.string.theme_select),
                size = 22,
                bold = true,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            themes.values
                .chunked(
                    if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) 1 else 2
                )
                .forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { preset ->
                            val i = preset.id
                            val p = com.flipanddown.app.ui.theme.palette(i, systemDark)
                            val shape = RoundedCornerShape(16.dp)
                            Row(
                                Modifier.weight(1f)
                                    .clip(shape)
                                    .background(p.background)
                                    .border(
                                        if (i == mode) 2.dp else 1.dp,
                                        if (i == mode) colors.secondary
                                        else colors.outline.copy(alpha = .3f),
                                        shape,
                                    )
                                    .clickable {
                                        select(i)
                                        open = false
                                    }
                                    .semantics { selected = i == mode }
                                    .heightIn(min = 72.dp)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Label(
                                    str(preset.name),
                                    size = 15,
                                    bold = true,
                                    color = p.text,
                                    modifier = Modifier.weight(1f),
                                )
                                if (i == mode) Label("✓", size = 18, bold = true, color = p.text)
                            }
                        }
                    }
                }
            Link(str(R.string.cancel), Modifier.fillMaxWidth()) { open = false }
        }
}
