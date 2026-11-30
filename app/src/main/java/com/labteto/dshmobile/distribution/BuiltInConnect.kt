package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import com.labteto.dshmobile.runtime.RuntimeAction

/**
 * What the Connect screen takes from the distribution for the harness that runs on this phone.
 *
 * On the GitHub distribution the built-in harness has its own card, set-up page and control page
 * (and the Termux card moves behind "Use Termux instead"). On Google Play there is none of that: the
 * card is the Termux one alone, exactly as on a phone that cannot run the built-in harness.
 * `rememberBuiltInConnect` is the same function in both flavors.
 */
@Stable
class BuiltInConnect(
    /** The built-in action a pinned button offers (open the set-up page, free space...). */
    val onAction: (RuntimeAction) -> Unit,
    /** The "This phone" card came on screen: whatever the built-in harness reads when it does. */
    val onLoopbackShown: () -> Unit,
    /** The card for the harness on this phone. [thisPhoneCard] is the Termux one. */
    val loopbackCard: @Composable (
        recordAttempt: (() -> Unit) -> Unit,
        thisPhoneCard: @Composable (recordAttempt: (() -> Unit) -> Unit) -> Unit,
    ) -> Unit,
    /** The full-screen pages the card opens, composed over the screen. */
    val pages: @Composable () -> Unit,
)
