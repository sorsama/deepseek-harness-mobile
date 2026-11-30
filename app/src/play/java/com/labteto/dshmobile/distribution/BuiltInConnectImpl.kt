package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.labteto.dshmobile.ui.screens.connect.ConnectUiState
import com.labteto.dshmobile.ui.screens.connect.ConnectViewModel

/**
 * The Google Play distribution has no built-in harness: the card for the harness on this phone is
 * the Termux one alone, with no set-up page, control page or "Use Termux instead" behind it.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun rememberBuiltInConnect(viewModel: ConnectViewModel, state: ConnectUiState): BuiltInConnect = remember {
    BuiltInConnect(
        onAction = {},
        onLoopbackShown = {},
        loopbackCard = { recordAttempt, thisPhoneCard -> thisPhoneCard(recordAttempt) },
        pages = {},
    )
}
