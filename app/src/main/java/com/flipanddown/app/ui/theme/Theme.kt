package com.flipanddown.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

@Composable
fun FlipTheme(mode: Int = 0, accent: Int = 0, content: @Composable () -> Unit) {
    val (bg, fg, dark) = palette(mode, isSystemInDarkTheme())
    val scheme =
        remember(bg, fg, dark, accent) {
            val base = if (dark) darkColorScheme() else lightColorScheme()
            base.copy(
                background = bg,
                surface = bg,
                onSurface = fg,
                onBackground = fg,
                primary = fg,
                onPrimary = bg,
                secondary = visibleAccent(accent, bg, fg),
                outline = fg.copy(alpha = .55f),
                surfaceVariant = fg.copy(alpha = .06f),
                error = if (dark) androidx.compose.ui.graphics.Color(0xFFFFA99B) else warning,
            )
        }
    MaterialTheme(
        scheme,
        typography =
            remember { Typography(bodyLarge = TextStyle(fontFamily = face, fontSize = 15.sp)) },
        content = content,
    )
}
