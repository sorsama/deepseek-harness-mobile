package com.labteto.dshmobile.ui.input

import android.content.res.Configuration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareKeyboardTest {

    @Test
    fun `undefined and nokeys do not count as a hardware keyboard`() {
        assertFalse(isHardwareKeyboard(Configuration.KEYBOARD_UNDEFINED))
        assertFalse(isHardwareKeyboard(Configuration.KEYBOARD_NOKEYS))
    }

    @Test
    fun `qwerty and 12key count as a hardware keyboard`() {
        assertTrue(isHardwareKeyboard(Configuration.KEYBOARD_QWERTY))
        assertTrue(isHardwareKeyboard(Configuration.KEYBOARD_12KEY))
    }
}
