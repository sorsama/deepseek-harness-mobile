package com.labteto.dshmobile.ui.screens.runtime

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.labteto.dshmobile.ui.screens.connect.ConnectButtonVariant
import com.labteto.dshmobile.ui.screens.connect.DsConnectButton
import com.labteto.dshmobile.ui.theme.DsSpacing

// Small widgets the Models and API keys screen shares with the built-in harness's pages. They
// live in `main` because that screen is part of every distribution; the pages that also use them
// are in the `github` source set.

/**
 * A full-screen page's rise and fall: it rises once its window is on screen ([show]) and calls
 * [onClosed] when it has finished sinking away after [hide]. Before it has been shown, the
 * transition state already reads "hidden and idle", so closing waits for a page that was shown.
 */
internal class PageVisibility(val state: MutableTransitionState<Boolean>) {
    var shown by mutableStateOf(false)
        private set
    var hiding by mutableStateOf(false)
        private set

    fun show() {
        shown = true
        state.targetState = true
    }

    fun hide() {
        hiding = true
        state.targetState = false
    }
}

@Composable
internal fun rememberPageVisibility(onClosed: () -> Unit): PageVisibility {
    val page = remember { PageVisibility(MutableTransitionState(false)) }
    val closed = rememberUpdatedState(onClosed)
    val state = page.state
    LaunchedEffect(page.hiding, page.shown, state.currentState, state.isIdle) {
        // Dismissed before the window was ready: there is nothing to animate away.
        if (page.hiding && (!page.shown || !state.currentState && state.isIdle)) closed.value()
    }
    return page
}

/** A dialog's two buttons, end-aligned, the confirming one last. */
@Composable
internal fun DialogButtons(
    dismiss: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    danger: Boolean = false,
) {
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
    ) {
        DsConnectButton(text = dismiss, onClick = onDismiss, variant = ConnectButtonVariant.Ghost)
        DsConnectButton(text = confirm, onClick = onConfirm, variant = if (danger) ConnectButtonVariant.Danger else ConnectButtonVariant.Primary)
    }
}
