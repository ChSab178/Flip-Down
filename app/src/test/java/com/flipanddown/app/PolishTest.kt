package com.flipanddown.app

import com.flipanddown.app.service.needsAlert
import com.flipanddown.app.ui.home.keypad
import org.junit.Assert.*
import org.junit.Test

class PolishTest {
    @Test
    fun keypadEditing() {
        assertEquals("1", keypad("25", "1", true))
        assertEquals("240", keypad("24", "0", false))
        assertEquals("240", keypad("240", "5", false))
        assertEquals("24", keypad("240", "⌫", false))
        assertEquals("", keypad("24", "C", false))
    }

    @Test
    fun alertVisibility() {
        assertFalse(needsAlert(true, false, true, true))
        assertTrue(needsAlert(true, false, false, true))
        assertTrue(needsAlert(true, false, true, false))
        assertFalse(needsAlert(false, false, false, false))
        assertFalse(needsAlert(true, true, false, false))
    }
}
