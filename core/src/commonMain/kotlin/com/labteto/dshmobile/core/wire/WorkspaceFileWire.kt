package com.labteto.dshmobile.core.wire

import com.labteto.dshmobile.core.wire.dto.WorkspaceByteReadOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The path base on the Session's actual execution host, not the mobile device. */
data class WorkspaceFileRoot(val path: String?, val hostId: String? = null)

private val driveRooted = Regex("^[A-Za-z]:[/\\\\]")
private fun absolute(path: String) = path.startsWith('/') || path.startsWith("\\\\") || driveRooted.containsMatchIn(path)

private fun WorkspaceFileRoot?.absoluteFilePath(path: String): String? {
    if (path.isEmpty() || '\u0000' in path) return null
    if (absolute(path)) return path
    // A drive-relative or root-relative Windows path is not a workspace-relative name.
    if (path.startsWith('\\') || Regex("^[A-Za-z]:").containsMatchIn(path)) return null
    val root = this?.path?.takeIf { absolute(it) && '\u0000' !in it } ?: return null
    if (path == ".") return root
    return root.trimEnd('/', '\\') + "/" + path
}

internal fun workspaceFilePathArgs(sessionId: String, path: String? = null) = buildJsonObject {
    put("workspaceFileScopeId", sessionId)
    path?.let { put("path", it) }
}

internal fun workspaceFileLocationArgs(
    sessionId: String,
    path: String,
    root: WorkspaceFileRoot?,
    options: WorkspaceByteReadOptions? = null,
    resolvedBaseFile: String? = null,
): JsonObject? {
    val baseFile = options?.baseFile
    val locationPath = if (baseFile == null) root.absoluteFilePath(path) ?: return null else path
    val locationOptions = if (baseFile == null) options else {
        // Keep the relative resource unchanged. The Host, not mobile, checks it against its base file.
        options.copy(baseFile = root.absoluteFilePath(resolvedBaseFile ?: baseFile) ?: return null)
    }
    return buildJsonObject {
        put("workspaceFileScopeId", sessionId)
        put("location", buildJsonObject {
            put("path", locationPath)
            root?.hostId?.let { put("hostId", it) }
        })
        locationOptions?.let { put("options", encodeToJsonElement(WorkspaceByteReadOptions.serializer(), it)) }
    }
}

internal fun RpcError.fileDescriptorMismatch(endpoint: String, mismatch: String): Boolean =
    code == "gateway/arguments-invalid" &&
        message == "typert gateway: $endpoint: args fields do not match the descriptor: $mismatch" &&
        (details as? JsonObject)?.get("endpoint").let { it == null || it == JsonPrimitive(endpoint) }

internal const val FILE_LOCATION_REQUIRED = "missing \"location\"; unexpected \"path\""

internal fun workspaceFileAddressUnavailable() = RpcError(
    "workspace-file/location-unavailable", "No absolute workspace file location is available for this session",
)

/** Watch a named file. The earliest host only accepts the workspace scope, once per panel. */
fun RemoteStreamMux.workspaceFileChanges(
    sessionId: String,
    path: String?,
    root: WorkspaceFileRoot? = null,
): Flow<JsonElement> {
    val endpoint = "workspaceFiles/changes"
    fun atLocation(file: String): Flow<JsonElement> = kotlinx.coroutines.flow.flow {
        val args = workspaceFileLocationArgs(sessionId, file, root)
            ?: throw RemoteStreamException(workspaceFileAddressUnavailable(), carrier = false)
        emitAll(openStream(endpoint, args))
    }
    if (root?.hostId != null && path != null) return atLocation(path)
    return openStream(endpoint, workspaceFilePathArgs(sessionId, path)).catch { error ->
        if (path != null && error is RemoteStreamException && !error.carrier &&
            error.error.fileDescriptorMismatch(endpoint, FILE_LOCATION_REQUIRED)
        ) emitAll(atLocation(path)) else throw error
    }
}

/** Only this exact descriptor refusal identifies the early workspace-wide watch. */
fun RpcError.requiresWorkspaceWideWatch(): Boolean =
    fileDescriptorMismatch("workspaceFiles/changes", "unexpected \"path\"")
