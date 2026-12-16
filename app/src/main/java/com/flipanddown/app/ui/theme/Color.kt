package com.flipanddown.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.flipanddown.app.R

val paper = Color(0xFFF6F3ED)
val ink = Color(0xFF292724)
val warning = Color(0xFFAD3424)

data class Palette(val background: Color, val text: Color, val dark: Boolean)

data class ThemePreset(val id: Int, val name: Int, val palette: Palette?)

data class AccentPreset(val id: Int, val name: Int, val color: Color)

// IDs are persisted. New presets may be inserted anywhere without renumbering existing entries.
val themes =
    listOf(
            ThemePreset(0, R.string.system, null),
            ThemePreset(1, R.string.light, Palette(paper, ink, false)),
            ThemePreset(2, R.string.dark, Palette(Color(0xFF191816), paper, true)),
            ThemePreset(3, R.string.amoled, Palette(Color.Black, paper, true)),
            ThemePreset(
                4,
                R.string.theme_sage,
                Palette(Color(0xFFEBF2E7), Color(0xFF223E31), false),
            ),
            ThemePreset(
                5,
                R.string.theme_dune,
                Palette(Color(0xFFFFEEDB), Color(0xFF502F20), false),
            ),
            ThemePreset(
                6,
                R.string.theme_ocean,
                Palette(Color(0xFF101D31), Color(0xFFE3EEFF), true),
            ),
            ThemePreset(
                7,
                R.string.theme_orchid,
                Palette(Color(0xFF291929), Color(0xFFFFE6F1), true),
            ),
        )
        .associateBy { it.id }

fun palette(mode: Int, systemDark: Boolean): Palette =
    themes[mode]?.palette ?: requireNotNull(themes.getValue(if (systemDark) 2 else 1).palette)

val accents =
    listOf(
            AccentPreset(0, R.string.coral, Color(0xFFD55E3B)),
            AccentPreset(1, R.string.green, Color(0xFF4D795C)),
            AccentPreset(2, R.string.blue, Color(0xFF48638F)),
            AccentPreset(3, R.string.plum, Color(0xFF89507D)),
            AccentPreset(4, R.string.teal, Color(0xFF007D80)),
            AccentPreset(5, R.string.berry, Color(0xFFB33866)),
            AccentPreset(6, R.string.ochre, Color(0xFF996700)),
            AccentPreset(7, R.string.indigo, Color(0xFF6250B5)),
        )
        .associateBy { it.id }

// Existing presets use non-negative IDs. Custom colors are opaque, signed ARGB values.
fun parseAccent(input: String): Int? {
    val hex = input.trim().removePrefix("#")
    if (hex.length != 6 || !hex.all { it in "0123456789abcdefABCDEF" }) return null
    return hex.toInt(16) or 0xFF000000.toInt()
}

fun accentColor(id: Int) =
    if (id in -16777216..-1) Color(id) else (accents[id] ?: accents.getValue(0)).color

fun visibleAccent(id: Int, background: Color, foreground: Color): Color {
    val source = accentColor(id)
    val bg = background.luminance()
    for (step in 0..20) {
        val candidate = lerp(source, foreground, step / 20f)
        val value = candidate.luminance()
        if ((maxOf(value, bg) + .05f) / (minOf(value, bg) + .05f) >= 3f) return candidate
    }
    return foreground
}

internal fun replaceChannel(argb: Int, shift: Int, value: Int): Int =
    (argb and (255 shl shift).inv()) or (value.coerceIn(0, 255) shl shift)
