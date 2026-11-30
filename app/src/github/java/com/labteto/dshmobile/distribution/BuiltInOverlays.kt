package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.ui.screens.runtime.BuiltInControlsOverlay
import com.labteto.dshmobile.ui.screens.runtime.OpenRuntimeControls

/** A harness update notification was tapped: the built-in harness's control page, over whatever is on screen. */
@Composable
fun BuiltInOverlays() {
    val openRuntimeControls by OpenRuntimeControls.requested.collectAsStateWithLifecycle()
    BuiltInControlsOverlay(
        open = openRuntimeControls,
        atLog = false,
        onClose = OpenRuntimeControls::done,
    )
}
