package com.labteto.dshmobile.ui.input

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

internal fun isHardwareKeyboard(keyboard: Int): Boolean =
    keyboard == Configuration.KEYBOARD_QWERTY || keyboard == Configuration.KEYBOARD_12KEY

@Composable
actual fun hardwareKeyboardAttached(): Boolean =
    isHardwareKeyboard(LocalConfiguration.current.keyboard)
