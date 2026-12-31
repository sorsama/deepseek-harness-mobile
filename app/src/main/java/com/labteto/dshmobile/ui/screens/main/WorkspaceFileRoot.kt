package com.labteto.dshmobile.ui.screens.main

import com.labteto.dshmobile.core.session.effectiveWorkingDirectory
import com.labteto.dshmobile.core.wire.WorkspaceFileRoot
import com.labteto.dshmobile.data.SessionStore
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun workspaceFileRoot(cwd: String?, projections: Map<String, JsonElement>?): WorkspaceFileRoot {
    val host = projections?.get("workingDirectoryHost") as? JsonObject
    val id = (host?.get("id") as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotBlank() }?.content
    val hostCwd = (host?.get("cwd") as? JsonPrimitive)?.takeIf { it.isString }?.content
    return if (id != null) WorkspaceFileRoot(hostCwd, id)
    else WorkspaceFileRoot(effectiveWorkingDirectory(projections, cwd))
}

internal fun SessionStore.workspaceFileRootFor(key: ComposerKey): WorkspaceFileRoot = workspaceFileRoot(
    sessions.value.firstOrNull { it.sessionId == key.sessionId }?.cwd,
    (currentConversation.value?.takeIf { it.sessionId == key.sessionId }
        ?: subagentConversation.value?.takeIf { it.sessionId == key.sessionId })?.projections,
)
