package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.core.session.ChatNode
import com.labteto.dshmobile.core.wire.dto.PermissionSelect
import com.labteto.dshmobile.runtime.workspace.ProjectList

/**
 * The chat's notice for the harness on this phone when it is down (its own text and a Restart
 * button), shown instead of [otherwise], the connection error and "Reconnecting" strips.
 */
@Composable
fun BuiltInChatNoticeSlot(otherwise: @Composable () -> Unit) {
    com.labteto.dshmobile.ui.screens.runtime.BuiltInChatNotice(otherwise = otherwise)
}

/** A command refused for want of a sandbox: on the built-in harness, one tap switches the session's mode. */
@Composable
fun SandboxRefusalSlot(
    nodes: List<ChatNode>,
    permissions: PermissionSelect?,
    pending: String?,
    onSwitch: (String) -> Unit,
) {
    com.labteto.dshmobile.ui.screens.runtime.SandboxRefusalNotice(
        nodes = nodes,
        permissions = permissions,
        pending = pending,
        onSwitch = onSwitch,
    )
}

/** The harness could not start a session because a project folder on this phone is gone. */
fun isMissingProjectFolderError(message: String?): Boolean = ProjectList.isMissingFolderError(message)

/** On a harness this phone runs itself, the plugin market is told so (see PluginMarketView). */
@Composable
fun rememberOnBuiltInHarness(): Boolean {
    val onBuiltIn by androidx.hilt.navigation.compose.hiltViewModel<com.labteto.dshmobile.ui.screens.runtime.ProjectsViewModel>()
        .operations.onBuiltInState.collectAsStateWithLifecycle()
    return onBuiltIn
}
