package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import com.labteto.dshmobile.core.session.ChatNode
import com.labteto.dshmobile.core.wire.dto.PermissionSelect

/** No built-in harness on Google Play: the chat only ever shows its own connection strips. */
@Composable
fun BuiltInChatNoticeSlot(otherwise: @Composable () -> Unit) {
    otherwise()
}

/** No built-in harness, so no sandbox switch to offer. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun SandboxRefusalSlot(
    nodes: List<ChatNode>,
    permissions: PermissionSelect?,
    pending: String?,
    onSwitch: (String) -> Unit,
) = Unit

/** No project folders on this phone on Google Play. */
@Suppress("UNUSED_PARAMETER")
fun isMissingProjectFolderError(message: String?): Boolean = false

/** The harness is never the one on this phone. */
@Composable
fun rememberOnBuiltInHarness(): Boolean = false
