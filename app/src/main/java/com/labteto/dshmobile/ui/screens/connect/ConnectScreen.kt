package com.labteto.dshmobile.ui.screens.connect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.connection.ConnectMode
import com.labteto.dshmobile.distribution.rememberBuiltInConnect

/**
 * The Android Connect screen: the shared screen (`ConnectContent` in `:sharedUi`) with the things
 * only Android adds.
 *
 *  - The view model, Hilt's, which owns the [ConnectController] the shared screen drives.
 *  - The lifecycle: refresh the Recent liveness when the screen comes back, and watch the harness on
 *    this phone only while the "This phone" card is showing.
 *  - The "This phone" cards: the Termux card ([ThisPhoneCard]), which runs the harness through
 *    Termux, and, in the GitHub distribution, the built-in harness ([rememberBuiltInConnect]) with
 *    its set-up and control pages. Where the built-in harness cannot run (a phone without a 64-bit
 *    ABI, or the Google Play distribution, which has none), the Termux card is all there is; where
 *    it can, Termux is the second way, behind "Use Termux instead".
 *
 * Android offers everything ([ConnectFeatures.All]).
 */
@Composable
fun ConnectScreen(
    onOpenSettings: () -> Unit,
    onPair: (prefillUrl: String?) -> Unit,
    viewModel: ConnectViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val controller = viewModel.controller
    // Also fires when the screen comes back from pairing, settings or a dropped connection, because
    // each of those removes this screen from composition. The view model outlives it, so without
    // this a Recent row keeps whatever verdict it was last given — "unavailable" included.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { controller.refreshRecent() }

    val builtIn = rememberBuiltInConnect(viewModel, state)

    val loopbackMode = state.mode == ConnectMode.LOOPBACK
    // The "this phone" watch lives exactly as long as the card is on screen in that mode. The
    // ViewModel is scoped to the activity, so it cannot tell when this screen went away, and a
    // poll nobody is looking at is two requests a tick for nothing.
    LifecycleResumeEffect(loopbackMode) {
        if (loopbackMode) {
            controller.refreshTermux()
            controller.startLoopbackWatch()
            // The sizes on the card come from the latest release's manifest.
            builtIn.onLoopbackShown()
        }
        onPauseOrDispose { controller.stopLoopbackWatch() }
    }

    ConnectContent(
        state = state,
        controller = controller,
        features = ConnectFeatures.All,
        onOpenSettings = onOpenSettings,
        onPair = onPair,
        loopbackCard = { recordAttempt ->
            builtIn.loopbackCard(recordAttempt) { record ->
                ThisPhoneCard(state = state, viewModel = viewModel, onRecordAttempt = record)
            }
        },
        onBuiltInAction = builtIn.onAction,
    )

    builtIn.pages()
}
