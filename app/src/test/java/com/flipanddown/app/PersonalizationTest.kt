package com.flipanddown.app

import androidx.compose.ui.graphics.luminance
import com.flipanddown.app.data.Options
import com.flipanddown.app.ui.components.batteryStatus
import com.flipanddown.app.ui.home.*
import com.flipanddown.app.ui.theme.*
import org.junit.Assert.*
import org.junit.Test

class PersonalizationTest {
    @Test
    fun batteryStates() {
        assertEquals(
            listOf(R.string.power_restricted, R.string.power_exempt),
            batteryStatus(true, true),
        )
        assertEquals(
            listOf(R.string.power_allowed, R.string.power_standard),
            batteryStatus(false, false),
        )
        assertEquals(listOf(R.string.power_exempt), batteryStatus(null, true))
    }

    @Test
    fun accentsAreReadable() {
        assertEquals(-1, parseAccent("#ffffff"))
        assertEquals(-16777216, parseAccent("000000"))
        assertNull(parseAccent("00zz00"))
        assertNull(parseAccent("fff"))
        assertEquals(accents.getValue(0).color, accentColor(99))
        for (mode in themes.keys) {
            val (bg, fg) = palette(mode, false)
            for (id in accents.keys.toList() + listOf(-1, -16777216)) {
                val a = visibleAccent(id, bg, fg).luminance()
                val b = bg.luminance()
                assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 3f)
            }
        }
    }

    @Test
    fun labels() {
        val labels = Options(mapOf("labels" to "Practice\nStudy")).customLabels
        assertEquals(2, labels.size)
        assertFalse(validLabel(" study ", labels))
        assertFalse(validLabel(" ", labels))
        assertFalse(validLabel("a\nb", labels))
        assertTrue(validLabel("Sketching", labels))
    }

    @Test
    fun noLabelIsLastAndDefault() {
        val choices = focusLabels(listOf("Work"), listOf("Yoga", "Code"), "No label")
        assertEquals(listOf("Work", "Yoga", "Code", "No label"), choices)
        assertEquals(3, selectedIndex(choices, null))
        assertEquals(3, selectedIndex(choices, "Deleted"))
        assertEquals(1, selectedIndex(choices, "Yoga"))
    }

    @Test
    fun customColorEditsPreserveOtherChannelsAndOpacity() {
        val original = requireNotNull(parseAccent("#123456"))
        assertEquals(parseAccent("FF3456"), replaceChannel(original, 16, 255))
        assertEquals(parseAccent("120056"), replaceChannel(original, 8, 0))
        assertEquals(parseAccent("1234AB"), replaceChannel(original, 0, 171))
        assertEquals(original, Options(mapOf("accent" to original.toString())).int("accent"))
    }

    @Test
    fun palettes() {
        assertEquals(7, (1..7).map { palette(it, false).background }.distinct().size)
        assertTrue(palette(0, true).dark)
        assertFalse(palette(4, true).dark)
    }
}
