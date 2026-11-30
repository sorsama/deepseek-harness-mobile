package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable

/**
 * The Google Play distribution updates through Google Play and nothing else: no release check, no
 * download, no installer. Only the app.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun UpdatesHost(
    toast: (String) -> Unit,
    showSettings: Boolean,
    content: @Composable () -> Unit,
) {
    content()
}
