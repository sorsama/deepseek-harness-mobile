package com.labteto.dshmobile.ui.screens.main.preview

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.session.effectiveWorkingDirectory
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.core.wire.WorkspaceFileRoot
import com.labteto.dshmobile.core.wire.dto.WorkspaceByteRange
import com.labteto.dshmobile.core.wire.dto.WorkspaceByteReadOptions
import com.labteto.dshmobile.core.wire.dto.WorkspaceFileRange
import com.labteto.dshmobile.core.wire.dto.WorkspaceFileStat
import com.labteto.dshmobile.data.SessionStore
import com.labteto.dshmobile.ui.screens.main.ComposerKey
import com.labteto.dshmobile.ui.screens.main.PreviewTab
import com.labteto.dshmobile.ui.screens.main.requireValue
import com.labteto.dshmobile.ui.screens.main.workspacePath
import com.labteto.dshmobile.ui.screens.main.workspaceFileRootFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The window a copy is streamed in; the same size the wire's byte range defaults to. */
private const val SAVE_WINDOW = 256 * 1024

/**
 * Whether a refusal from the host means "this file is bigger than I will send". The host does not
 * publish a dedicated code, so the wording of the code and message is all there is to go on.
 */
internal fun looksTooLarge(code: String, message: String?): Boolean {
    val text = (code + " " + message.orEmpty()).lowercase()
    return "too-large" in text || "too large" in text || "toolarge" in text || "exceeds" in text
}

/** Whether the host's answer is "there is no such file": the one refusal worth a second look. */
private fun RpcResult<*>.isNotFound(): Boolean =
    this is RpcResult.Err && error.code == "workspace-file/not-found"

private val WINDOWS_DRIVE_REGEX = Regex("^[A-Za-z]:[/\\\\]")

/**
 * Where a relative [requestedPath] may really point, when the session's active [effectiveCwd] (a
 * configured working directory, or a worktree) sits inside or differs from [workspaceRoot].
 *
 * Models write links relative to the directory they work in (`art/shot.png`), while `workspaceFiles/`
 * `stat` and `readBytes` resolve a relative path against the workspace root — so a link that is
 * right on screen is a `workspace-file/not-found` on the wire. The working directory as a workspace
 * path is tried first because it stays inside the workspace the host serves; the absolute host path
 * follows, which is the only form that reaches a worktree outside the root.
 *
 * Nothing is offered when there is nothing to fall back to: the path is absolute already, or the
 * working directory is absent or is the root itself.
 */
internal fun workingDirectoryFallbackPaths(
    requestedPath: String,
    workspaceRoot: String?,
    effectiveCwd: String?,
): List<String> {
    val requested = requestedPath.trim()
    if (requested.isEmpty() ||
        requested.startsWith("/") ||
        requested.startsWith("\\") ||
        WINDOWS_DRIVE_REGEX.containsMatchIn(requested)
    ) {
        return emptyList()
    }
    val directory = effectiveCwd?.trim()?.replace('\\', '/')?.trimEnd('/')?.takeIf { it.isNotEmpty() }
        ?: return emptyList()
    val root = workspaceRoot?.trim()?.replace('\\', '/')?.trimEnd('/')?.takeIf { it.isNotEmpty() }
    val relative = workspacePath(requested).takeIf { it != "." } ?: return emptyList()
    val candidates = LinkedHashSet<String>(2)
    val ignoreCase = root != null && root.length >= 2 && root[0].isLetter() && root[1] == ':'
    if (root != null && directory.startsWith("$root/", ignoreCase = ignoreCase)) {
        val insideRoot = directory.substring(root.length + 1).trim('/')
        if (insideRoot.isNotEmpty()) {
            // A link that already carries the working directory is not prefixed a second time
            // (neither as a workspace path nor as an absolute host path).
            if (relative.equals(insideRoot, ignoreCase = ignoreCase) ||
                relative.startsWith("$insideRoot/", ignoreCase = ignoreCase)
            ) {
                return emptyList()
            }
            candidates.add("$insideRoot/$relative")
        }
    }
    if (root == null || !directory.equals(root, ignoreCase = ignoreCase)) {
        candidates.add("$directory/$relative")
    }
    return candidates.toList()
}

/**
 * Brings one [PreviewTab] up to date from the host: what the file is, then the text or bytes its
 * kind needs. All of it is written into the tab, so the tab can be switched away from and back to
 * without losing its place, and the inline preview and the full viewer read the same state.
 *
 * Reads stay inside the caps ([MAX_PREVIEW_BYTES], [MAX_PREVIEW_TEXT]). A file over its cap is not
 * an error: the tab is marked [PreviewTab.tooLarge] and the body offers to save a copy, which
 * streams the file without holding it in memory.
 */
internal class PreviewLoader(
    /** The host's API, or null while there is no connection to it. */
    private val api: () -> DshApiClient?,
    private val sessionId: String,
    private val tab: PreviewTab,
    private val scope: CoroutineScope,
    /** A string resource by id. */
    private val string: (Int) -> String,
    private val resolver: () -> ContentResolver,
    private val onDirectory: (String) -> Unit,
    /** The session's `cwd`: the directory the workspace protocol resolves a relative path against. */
    private val workspaceRoot: () -> String?,
    /** Where the agent is working (`effectiveWorkingDirectory`), read only when a relative path misses. */
    private val effectiveCwd: () -> String?,
    private val fileRoot: () -> WorkspaceFileRoot = { WorkspaceFileRoot(effectiveCwd() ?: workspaceRoot()) },
) {
    constructor(
        store: SessionStore,
        key: ComposerKey,
        tab: PreviewTab,
        context: Context,
        scope: CoroutineScope,
        onDirectory: (String) -> Unit,
    ) : this(
        { store.apiForHost(key.host) }, key.sessionId, tab, scope, context::getString,
        context::getContentResolver, onDirectory,
        workspaceRoot = { store.sessions.value.firstOrNull { it.sessionId == key.sessionId }?.cwd },
        effectiveCwd = {
            val session = store.sessions.value.firstOrNull { it.sessionId == key.sessionId }
            val conversation = store.currentConversation.value
                ?.takeIf { store.currentSessionId.value == key.sessionId }
            effectiveWorkingDirectory(conversation?.projections, session?.cwd)
        },
        fileRoot = { store.workspaceFileRootFor(key) },
    )

    /** The stat the read in flight is working from, once it has one. Only touched on the scope's thread. */
    private var reading: WorkspaceFileStat? = null

    /**
     * The path the host resolved this file at: [PreviewTab.path], unless that path only exists under
     * the session's working directory (see [workingDirectoryFallbackPaths]).
     */
    @Volatile
    private var resolvedPath: String = tab.path

    /**
     * Loads what is missing; with [more], the next page of a paged text file.
     *
     * One read runs at a time. The tab can be told to start over while one is in flight: Refresh
     * and Retry do it, and so does the host reporting the file changed, which clears the tab's stat
     * from outside this class. That read's answer belongs to the file as it was, so when it ends
     * with the stat gone it is dropped and the file is read again. Leaving it would strand the tab
     * with old content, or an error, and no stat, which nothing would ever load out of.
     */
    fun load(more: Boolean = false) {
        if (tab.busy) return
        tab.busy = true
        tab.error = null
        scope.launch {
            var startOver = false
            try {
                run(more)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tab.error = e.message ?: string(R.string.panel_failed)
            } finally {
                startOver = reading != null && tab.stat == null
                reading = null
                tab.busy = false
            }
            if (startOver) {
                forget()
                load()
            }
        }
    }

    /**
     * Forgets what was loaded and reads the file again. The read is started here, not left to the
     * stat change: after a load that failed before it had a stat (offline, file gone) the stat is
     * already null, nothing changes, and a Retry that only cleared the error left a blank preview.
     */
    fun refresh() {
        forget()
        tab.stat = null
        load()
    }

    private fun forget() {
        tab.error = null
        tab.text = null
        tab.bytes = null
        // The file is looked up again from the path the tab was opened at, not from where it last
        // resolved: the working directory behind it may have moved since.
        resolvedPath = tab.path
    }

    /**
     * The stat for the file behind [resolvedPath], looked for under the session's working directory
     * when the workspace root cannot find it.
     *
     * The first candidate that answers becomes [resolvedPath] for the reads that follow, so the tab
     * goes on showing the link as it was written while the bytes come from where the file really is.
     * A working directory that finds nothing either leaves [resolvedPath] alone, and the caller
     * reports the host's own answer for the path it asked about.
     */
    private suspend fun statWithWorkingDirectoryFallback(api: DshApiClient, root: WorkspaceFileRoot): RpcResult<WorkspaceFileStat> {
        val direct = api.workspaceFileStat(sessionId, resolvedPath, root)
        if (!direct.isNotFound()) return direct
        // The non-local working directory is already used by the location request. Never reinterpret
        // a remote miss against the local header cwd.
        if (root.hostId != null) return direct
        val candidates = workingDirectoryFallbackPaths(
            requestedPath = tab.path,
            workspaceRoot = workspaceRoot(),
            effectiveCwd = effectiveCwd(),
        )
        for (candidate in candidates) {
            val attempt = api.workspaceFileStat(sessionId, candidate, root)
            if (!attempt.isNotFound()) {
                resolvedPath = candidate
                return attempt
            }
        }
        return direct
    }

    private suspend fun run(more: Boolean) {
        val api = api() ?: error(string(R.string.common_offline))
        val root = fileRoot()
        val statResult = statWithWorkingDirectoryFallback(api, root)
        // A reference guessed to be a file that names a folder (`.github`): browse it.
        if (statResult is RpcResult.Err && statResult.error.code == "workspace-file/not-regular-file" &&
            ((statResult.error.details as? JsonObject)?.get("kind") as? JsonPrimitive)?.content == "directory"
        ) {
            onDirectory(resolvedPath)
            return
        }
        val stat = statResult.requireValue()
        val changed = stat.version != tab.stat?.version
        if (changed) {
            tab.text = null
            tab.bytes = null
            tab.head = null
            tab.nextLine = 1
            tab.eof = false
            tab.tooLarge = false
            tab.capped = false
            tab.detail = null
            // A type read from the bytes may be different for new bytes; one from the name is not.
            if (tab.type?.sniffed == true) tab.type = null
        }
        tab.stat = stat
        reading = stat
        var type = tab.type ?: detectFileType(resolvedPath)
        if (type == null) {
            val head = readHead(api, root)
            tab.head = head
            type = detectFileType(resolvedPath, null, head) ?: FileType(PreviewKind.Binary, "bin", sniffed = true)
        }
        tab.type = type
        when (type.source) {
            PreviewSource.Bytes -> loadBytes(api, stat, root)
            PreviewSource.Head -> if (tab.head == null) tab.head = readHead(api, root)
            PreviewSource.Text -> if (type.needsWholeText) loadWhole(api, stat, root) else loadPage(api, stat, more, changed, root)
        }
    }

    private suspend fun readHead(api: DshApiClient, root: WorkspaceFileRoot): ByteArray =
        api.workspaceFileReadBytes(
            sessionId, resolvedPath, WorkspaceByteReadOptions(range = WorkspaceByteRange(0, HEAD_BYTES)), root,
        ).requireValue().data

    private suspend fun loadBytes(api: DshApiClient, stat: WorkspaceFileStat, root: WorkspaceFileRoot) {
        if (tab.bytes != null || tab.tooLarge) return
        if ((stat.bytes ?: 0) > MAX_PREVIEW_BYTES) {
            tab.tooLarge = true
            return
        }
        val result = api.workspaceFileReadBytes(sessionId, resolvedPath, root = root)
        if (result is RpcResult.Err && looksTooLarge(result.error.code, result.error.message)) {
            tab.tooLarge = true
            return
        }
        val data = result.requireValue()
        if (data.version != stat.version) error(string(R.string.panel_changed))
        if (data.data.size > MAX_PREVIEW_BYTES) {
            tab.tooLarge = true
            return
        }
        tab.bytes = data.data
        tab.eof = true
    }

    /** A document that only means something whole (JSON, a notebook): one read, never a page at a time. */
    private suspend fun loadWhole(api: DshApiClient, stat: WorkspaceFileStat, root: WorkspaceFileRoot) {
        if (tab.text != null || tab.tooLarge) return
        if ((stat.bytes ?: 0) > MAX_PREVIEW_TEXT) {
            tab.tooLarge = true
            return
        }
        val result = api.workspaceFileReadBytes(sessionId, resolvedPath, root = root)
        if (result is RpcResult.Err && looksTooLarge(result.error.code, result.error.message)) {
            tab.tooLarge = true
            return
        }
        val data = result.requireValue()
        if (data.version != stat.version) error(string(R.string.panel_changed))
        if (data.data.size > MAX_PREVIEW_TEXT) {
            tab.tooLarge = true
            return
        }
        tab.text = String(data.data, Charsets.UTF_8)
        tab.eof = true
    }

    private suspend fun loadPage(api: DshApiClient, stat: WorkspaceFileStat, more: Boolean, changed: Boolean, root: WorkspaceFileRoot) {
        if (tab.tooLarge || (tab.text != null && !more)) return
        val data = api.workspaceFileRead(sessionId, resolvedPath, WorkspaceFileRange(tab.nextLine), root).requireValue()
        if (data.version != stat.version) error(string(R.string.panel_changed))
        val current = tab.text.orEmpty()
        if (current.length + data.text.length > MAX_PREVIEW_TEXT) {
            // Nothing shown yet means the very first page is over the cap; otherwise stop growing.
            if (current.isEmpty()) tab.tooLarge = true else tab.capped = true
            return
        }
        tab.text = if (more && !changed) current + "\n" + data.text else data.text
        tab.nextLine = data.offset + data.lines
        tab.eof = data.eof || data.lines == 0
    }

    /**
     * Writes the file to [uri] (a document the person picked). Bytes already in the tab are written
     * as they are; otherwise the file is streamed from the host a window at a time, so a file over
     * the preview cap can still be saved. Returns whether it worked; a failed copy is deleted.
     */
    suspend fun saveTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        tab.saving = true
        try {
            val resolver = resolver()
            val out = resolver.openOutputStream(uri, "wt") ?: error("no output stream")
            try {
                out.use { stream ->
                    val loaded = tab.bytes
                    if (loaded != null) stream.write(loaded) else streamTo(stream)
                }
                true
            } catch (e: Exception) {
                runCatching { DocumentsContract.deleteDocument(resolver, uri) }
                throw e
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        } finally {
            tab.saving = false
        }
    }

    /** Streams the file as the host has it now to [out], a window at a time. */
    internal suspend fun streamTo(out: java.io.OutputStream) {
        val api = api() ?: error(string(R.string.common_offline))
        val path = resolvedPath
        val root = fileRoot()
        // Every window has to come from one version of the file, and that version is the first
        // window's, not the tab's stat. The stat is as old as the preview: held to it, a file that
        // was written again since (a zip the agent rebuilt) could not be saved until a refresh.
        var version: String? = null
        var offset = 0L
        while (true) {
            val data = api.workspaceFileReadBytes(
                sessionId, path, WorkspaceByteReadOptions(range = WorkspaceByteRange(offset, SAVE_WINDOW)), root,
            ).requireValue()
            if (version == null) version = data.version
            if (data.version != version) error(string(R.string.panel_changed))
            if (data.data.isEmpty()) break
            out.write(data.data)
            offset += data.data.size
            if (data.eof) break
        }
    }
}
