package com.labteto.dshmobile.models

import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.core.wire.dto.LlmDiscoveredModel
import com.labteto.dshmobile.core.wire.dto.LlmModelDiscoveryRequest
import com.labteto.dshmobile.core.wire.dto.ModelSelection
import com.labteto.dshmobile.core.wire.dto.SettingsPathOpView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** How the screen's list stands. */
sealed interface ModelsPhase {
    data object Loading : ModelsPhase
    data object Ready : ModelsPhase

    /** The harness does not offer the provider calls to this app. */
    data object Unsupported : ModelsPhase

    /** Loading failed; [message] is the harness's own words. */
    data class Failed(val message: String) : ModelsPhase
}

/** What the open editor is doing. */
enum class EditorWork { Saving, Removing, Checking }

/** The last thing the open editor finished. */
sealed interface EditorResult {
    /** The endpoint answered the draft and lists [count] models. */
    data class Checked(val count: Int) : EditorResult

    /** The harness refused; [message] is its own diagnostic, with any typed key masked out. */
    data class Failed(val message: String) : EditorResult

    /** Someone changed these settings since the screen read them. */
    data object Conflict : EditorResult
}

/** What a send waits on while the person decides about a plain-HTTP link. */
enum class PendingSend { Save, Check }

/**
 * The one provider being edited. It never holds the key: the field's text lives only in the
 * screen's composition, and each action is handed it for that one call.
 */
data class EditorState(
    val provider: String,
    /** Adopting a provider from "Add a provider" rather than editing one already set up. */
    val adding: Boolean,
    val baseUrlDraft: String,
    val profile: ProfileDraft,
    val revision: Long?,
    val creating: Boolean = false,
    val profileCommitted: Boolean = false,
    val discovered: List<LlmDiscoveredModel> = emptyList(),
    val work: EditorWork? = null,
    val result: EditorResult? = null,
    /** Set while a key is waiting for the plain-HTTP question to be answered. */
    val askCleartext: PendingSend? = null,
)

/** A screen-level announcement once an editor closes on success. */
sealed interface ModelsNotice {
    val displayName: String

    data class Saved(override val displayName: String, val restartNeeded: Boolean) : ModelsNotice
    data class KeyRemoved(override val displayName: String) : ModelsNotice
    data class ProviderRemoved(override val displayName: String) : ModelsNotice
}

data class ModelsState(
    val phase: ModelsPhase = ModelsPhase.Loading,
    val directory: ProviderDirectory? = null,
    val editor: EditorState? = null,
    val notice: ModelsNotice? = null,
    /** A key sent from here crosses a network in the clear. */
    val cleartext: Boolean = false,
    val refreshing: Boolean = false,
    val refreshError: String? = null,
    val savingDefault: Boolean = false,
) {
    val editing: ProviderRow? get() = editor?.let { e ->
        if (e.creating) customRow(e.profile.route, e.profile.displayName)
        else directory?.rows?.firstOrNull { it.provider == e.provider }
    }

    fun problem(typed: Boolean): ProfileProblem? {
        val e = editor ?: return null
        if (e.profileCommitted) return if (typed) null else ProfileProblem.Key
        return e.profile.problem(directory ?: return null, editing ?: return null, e.creating, e.baseUrlDraft, typed)
    }
}

/**
 * The Models screen's logic: read the directory, edit one provider at a time, and write through
 * the harness the way its own page does (`ProviderEditor.applyOnce`): profile fields as minimal
 * `settings/mutate` path ops fenced on the namespace revision, then the key through
 * `credentials/set`, then a fresh read.
 *
 * The key is never kept. It arrives as an argument, goes into exactly one call, and is masked out
 * of every message this class publishes or logs.
 */
class ModelsController(
    private val port: ModelsPort,
    private val scope: CoroutineScope,
    /** Whether a key sent from here crosses a network in the clear ([keyTravelsInClear]). */
    cleartext: Boolean,
    /** Diagnostics sink; it only ever sees provider ids, error codes and masked messages. */
    private val log: (String) -> Unit = {},
    /** Called after any write lands, so hints elsewhere can re-read readiness. */
    private val onChanged: () -> Unit = {},
) {
    private val _state = MutableStateFlow(ModelsState(cleartext = cleartext))
    val state: StateFlow<ModelsState> = _state.asStateFlow()

    /** The plain-HTTP question is asked once per screen; answering yes covers the rest of the visit. */
    private var cleartextAccepted = false
    private var loading: Job? = null

    fun load() {
        if (_state.value.editor != null || _state.value.savingDefault) return
        loading?.cancel()
        loading = scope.launch { reload() }
    }

    private suspend fun reload() {
        _state.update { it.copy(phase = if (it.directory == null) ModelsPhase.Loading else it.phase, refreshing = true, refreshError = null) }
        when (val load = loadProviderDirectory(port)) {
            is DirectoryLoad.Loaded -> _state.update { it.copy(phase = ModelsPhase.Ready, directory = load.directory, refreshing = false) }
            DirectoryLoad.Unsupported -> _state.update { it.copy(phase = ModelsPhase.Unsupported, refreshing = false) }
            is DirectoryLoad.Failed -> {
                log("models: load failed")
                // A failed refresh keeps the rows already shown; only a first load shows the failure.
                _state.update { if (it.directory == null) it.copy(phase = ModelsPhase.Failed(load.message), refreshing = false)
                    else it.copy(refreshError = load.message, refreshing = false) }
            }
        }
    }

    fun open(provider: String) {
        val s = _state.value
        val row = s.directory?.rows?.firstOrNull { it.provider == provider } ?: return
        if (s.editor != null || s.savingDefault || s.refreshing || row.isAccount) return
        val ns = s.directory.namespaces[row.settingsNs]
        _state.update {
            it.copy(
                editor = EditorState(provider, row.dormant, row.baseUrl.orEmpty(), ProfileDraft.open(ns, row), ns?.revision),
                notice = null,
            )
        }
    }

    fun createProvider() {
        val s = _state.value
        val directory = s.directory ?: return
        val ns = directory.namespaces[PI_AI] ?: return
        val api = directory.customProtocols.firstOrNull() ?: return
        if (!directory.writable || s.editor != null || s.savingDefault || s.refreshing) return
        val draft = ProfileDraft.open(ns, customRow("", "")).copy(api = api)
        _state.update { it.copy(editor = EditorState("", true, "", draft, ns.revision, creating = true), notice = null) }
    }

    fun updateProfile(profile: ProfileDraft) {
        val s = _state.value
        val e = s.editor ?: return
        if (s.directory?.writable != true || e.work != null || e.profileCommitted || e.result == EditorResult.Conflict) return
        val changedTarget = e.profile.api != profile.api || e.profile.route != profile.route
        _state.update { it.copy(editor = e.copy(profile = profile, result = null,
            discovered = if (changedTarget) emptyList() else e.discovered)) }
    }

    /** A separate revision and write for the deployment default. Existing sessions keep their selection. */
    fun setDefault(selection: ModelSelection?) {
        val s = _state.value
        val ns = s.directory?.namespaces?.get(DEFAULT_MODEL) ?: return
        if (!s.directory.writable || s.editor != null || s.savingDefault || s.refreshing) return
        if (selection != null && s.directory.catalog?.groups?.none { group ->
                group.id == selection.provider && group.models.any { it.id == selection.model }
            } != false) return
        val ops = mapOf("provider" to selection?.provider, "model" to selection?.model, "reasoningEffort" to selection?.reasoningEffort)
            .mapNotNull { (key, value) ->
                if (value != null) SettingsPathOpView.Set(listOf(key), JsonPrimitive(value))
                else if (ns.user.has(listOf(key))) SettingsPathOpView.Unset(listOf(key)) else null
            }
        if (ops.isEmpty()) return
        _state.update { it.copy(savingDefault = true, refreshError = null) }
        scope.launch {
            val result = runCatchingWire("") {
                when (val r = port.mutateSettings(DEFAULT_MODEL, ops, ns.revision)) {
                    is RpcResult.Ok -> null
                    is RpcResult.Err -> EditorResult.Failed(r.error.message)
                }
            }
            reload()
            if (result == null) onChanged()
            _state.update { it.copy(savingDefault = false, refreshError = (result as? EditorResult.Failed)?.message ?: it.refreshError) }
        }
    }

    fun close() {
        if (_state.value.editor?.work != null) return
        val committed = _state.value.editor?.profileCommitted == true
        _state.update { it.copy(editor = null) }
        if (committed) load()
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    fun setBaseUrl(text: String) = _state.update { s ->
        if (s.editor?.work != null || s.editor?.profileCommitted == true || s.editor?.result == EditorResult.Conflict) s
        else s.copy(editor = s.editor?.copy(baseUrlDraft = text, result = null, discovered = emptyList()))
    }

    /** Clears a check result or failure once the person edits again. */
    fun keyEdited() = _state.update { s ->
        if (s.editor?.result == EditorResult.Conflict) s else s.copy(editor = s.editor?.copy(result = null, discovered = emptyList()))
    }

    /** The person answered the plain-HTTP question. */
    fun answerCleartext(send: Boolean, key: String) {
        val pending = _state.value.editor?.askCleartext ?: return
        _state.update { s -> s.copy(editor = s.editor?.copy(askCleartext = null)) }
        if (!send) return
        cleartextAccepted = true
        when (pending) {
            PendingSend.Save -> save(key)
            PendingSend.Check -> check(key)
        }
    }

    /** Require at least one valid profile change or a new credential. */
    fun canSave(key: String): Boolean {
        val s = _state.value
        val row = s.editing ?: return false
        val editor = s.editor ?: return false
        if (editor.work != null || editor.askCleartext != null || editor.result == EditorResult.Conflict) return false
        if (keyProblemOf(key) != null || !baseUrlLooksValid(editor.baseUrlDraft)) return false
        val typed = key.trim().isNotEmpty()
        if (s.problem(typed) != null) return false
        if (typed && !row.keyWritable) return false
        val writesProfile = profileOps(row, editor, keyTyped = typed).isNotEmpty()
        // A read-only settings document still takes a key; it cannot take a profile change.
        if (writesProfile && s.directory?.writable == false) return false
        return typed || writesProfile
    }

    /** Whether the harness has a real check for this draft (see [check]). */
    fun canCheck(): Boolean {
        val s = _state.value
        val row = s.editing ?: return false
        val editor = s.editor ?: return false
        return row.family == ProviderFamily.PiAi && !editor.profileCommitted && editor.result != EditorResult.Conflict &&
            baseUrlLooksValid(editor.baseUrlDraft) &&
            (editor.baseUrlDraft.isNotBlank() || !row.declared && !editor.creating)
    }

    fun save(key: String) {
        val s = _state.value
        val row = s.editing ?: return
        val editor = s.editor ?: return
        if (editor.work != null || !canSave(key)) return
        val value = key.trim()
        if (value.isNotEmpty() && s.cleartext && !cleartextAccepted) {
            _state.update { it.copy(editor = editor.copy(askCleartext = PendingSend.Save)) }
            return
        }
        working(EditorWork.Saving)
        scope.launch {
            val failure = runCatchingWire(value) { write(row, editor, value) }
            if (failure != null) {
                // Keep the original revision after a conflict. Only closing and reopening can
                // rebase an edited list. A committed profile only retries the credential.
                if (failure == EditorResult.Conflict) reload()
                if (_state.value.editor?.profileCommitted == true) onChanged()
                finish(failure)
                return@launch
            }
            val restart = s.directory?.namespaces?.get(row.settingsNs)?.applies == "restart"
            reload()
            onChanged()
            val name = editor.profile.displayName.trim().ifEmpty { row.displayName }
            _state.update { it.copy(editor = null, notice = ModelsNotice.Saved(name, restart)) }
        }
    }

    /** The writes of one save; null when they all landed, else what the editor shows. */
    private suspend fun write(row: ProviderRow, editor: EditorState, key: String): EditorResult? {
        val ops = profileOps(row, editor, keyTyped = key.isNotEmpty())
        if (ops.isNotEmpty()) {
            when (val r = port.mutateSettings(row.settingsNs, ops, editor.revision)) {
                is RpcResult.Ok -> if (key.isNotEmpty()) _state.update { it.copy(editor = it.editor?.copy(profileCommitted = true)) }
                is RpcResult.Err -> {
                    log("models: settings write refused (${r.error.code}) for ${row.provider}")
                    return if (r.error.code == "settings/conflict") EditorResult.Conflict
                    else EditorResult.Failed(mask(r.error.message, key))
                }
            }
        }
        if (key.isNotEmpty()) {
            when (val r = port.setCredential(row.keyRef, key)) {
                is RpcResult.Ok -> Unit
                is RpcResult.Err -> {
                    log("models: key write refused (${r.error.code}) for ${row.provider}")
                    return EditorResult.Failed(mask(r.error.message, key))
                }
            }
        }
        return null
    }

    /** An unchanged route can use its saved credential or installed catalog. A changed
     * endpoint never receives a saved key or headers during discovery. */
    fun check(key: String) {
        val s = _state.value
        val row = s.editing ?: return
        val editor = s.editor ?: return
        if (editor.work != null || !canCheck() || keyProblemOf(key) != null) return
        val value = key.trim()
        if (value.isNotEmpty() && s.cleartext && !cleartextAccepted) {
            _state.update { it.copy(editor = editor.copy(askCleartext = PendingSend.Check)) }
            return
        }
        working(EditorWork.Checking)
        scope.launch {
            val failure = runCatchingWire(value) {
                val endpoint = editor.baseUrlDraft.trim()
                val request = LlmModelDiscoveryRequest(
                    provider = row.provider.takeIf { !editor.creating && endpoint == row.baseUrl.orEmpty() &&
                        (endpoint.isEmpty() || value.isEmpty() && editor.profile.api == row.api) },
                    baseURL = endpoint.ifBlank { null },
                    api = editor.profile.api,
                    apiKey = value.takeIf { it.isNotEmpty() },
                )
                when (val r = port.discoverModels(PI_AI, request)) {
                    is RpcResult.Ok -> {
                        val found = r.value.filter { it.id.isNotBlank() && (value.isEmpty() ||
                            !it.id.contains(value) && it.name?.contains(value) != true) }.distinctBy { it.id.trim() }
                        _state.update { it.copy(editor = it.editor?.copy(discovered = found)) }
                        EditorResult.Checked(found.size)
                    }
                    is RpcResult.Err -> {
                        log("models: check refused (${r.error.code}) for ${row.provider}")
                        EditorResult.Failed(mask(r.error.message, value))
                    }
                }
            }
            finish(failure)
        }
    }

    /** Remove the stored key; the profile stays, so the provider asks for a key again. */
    fun removeKey() {
        val s = _state.value
        val row = s.editing ?: return
        val editor = s.editor ?: return
        if (editor.work != null || !row.keyStored || !row.keyWritable) return
        working(EditorWork.Removing)
        scope.launch {
            val failure = runCatchingWire("") {
                when (val r = port.unsetCredential(row.keyRef)) {
                    is RpcResult.Ok -> Unit
                    is RpcResult.Err -> return@runCatchingWire EditorResult.Failed(r.error.message).also { log("models: key removal refused (${r.error.code})") }
                }
                // Removing a catalog pi-ai route's derived apiKeyEnv restores its native auth path (e.g. GEMINI_API_KEY, HF_TOKEN).
                val ns = s.directory?.namespaces?.get(row.settingsNs)
                val clearsDerivedRef = row.family == ProviderFamily.PiAi && !row.declared && row.nativeAuth != null &&
                    row.apiKeyEnv == deriveKeyRef(row.provider) && s.directory?.writable == true &&
                    ns != null && ns.user.has(row.settingsPath + "apiKeyEnv") && !ns.base.has(row.settingsPath + "apiKeyEnv")
                if (clearsDerivedRef) {
                    port.mutateSettings(row.settingsNs, listOf(SettingsPathOpView.Unset(row.settingsPath + "apiKeyEnv")), editor.revision)
                }
                null
            }
            if (failure != null) return@launch finish(failure)
            reload()
            onChanged()
            _state.update { it.copy(editor = null, notice = ModelsNotice.KeyRemoved(row.displayName)) }
        }
    }

    /**
     * Remove a provider the person added: its key first, so a failed second step leaves the row
     * visible and the whole thing retryable (`removeProviderProfile`), then the profile.
     * If `agent-default-model` points at the removed provider in the user layer, clear that stale
     * default so new chats fall back to the deployment default instead of failing.
     */
    fun removeProvider() {
        val s = _state.value
        val row = s.editing ?: return
        if (s.editor?.work != null || s.editor?.result == EditorResult.Conflict || !row.removable || s.directory?.writable != true) return
        working(EditorWork.Removing)
        scope.launch {
            val failure = runCatchingWire("") {
                val managedKey = row.apiKeyEnv == deriveKeyRef(row.provider) && row.keyStored && row.keyWritable &&
                    s.directory.rows.none { it.provider != row.provider && it.apiKeyEnv == row.keyRef }
                if (managedKey) {
                    // A credential deletion cannot be fenced by the settings revision. Check
                    // before deleting it as well as fencing the actual profile removal.
                    when (val fresh = port.describeSettings()) {
                        is RpcResult.Err -> return@runCatchingWire EditorResult.Failed(fresh.error.message)
                        is RpcResult.Ok -> if (!fresh.value.writable ||
                            fresh.value.namespaces.firstOrNull { it.ns == row.settingsNs }?.revision != s.editor?.revision
                        ) return@runCatchingWire EditorResult.Conflict
                    }
                    val r = port.unsetCredential(row.keyRef)
                    if (r is RpcResult.Err) return@runCatchingWire EditorResult.Failed(r.error.message)
                }
                when (val r = port.mutateSettings(row.settingsNs, listOf(SettingsPathOpView.Unset(row.settingsPath)), s.editor?.revision)) {
                    is RpcResult.Ok -> Unit
                    is RpcResult.Err -> return@runCatchingWire if (r.error.code == "settings/conflict") EditorResult.Conflict else EditorResult.Failed(r.error.message)
                }
                // Best-effort cleanup when the removed provider was pinned as the new-chat default.
                val defaultNs = s.directory.namespaces[DEFAULT_MODEL]
                if (defaultNs != null && defaultNs.user.string("provider") == row.provider) {
                    val clearOps = listOf("provider", "model", "reasoningEffort")
                        .filter { defaultNs.user.has(listOf(it)) }
                        .map { SettingsPathOpView.Unset(listOf(it)) }
                    if (clearOps.isNotEmpty()) {
                        port.mutateSettings(DEFAULT_MODEL, clearOps, defaultNs.revision)
                    }
                }
                null
            }
            if (failure != null) {
                reload()
                onChanged()
                return@launch finish(failure)
            }
            reload()
            onChanged()
            _state.update { it.copy(editor = null, notice = ModelsNotice.ProviderRemoved(row.displayName)) }
        }
    }

    private fun working(work: EditorWork) =
        _state.update { s -> s.copy(editor = s.editor?.copy(work = work, result = null, askCleartext = null)) }

    private fun finish(result: EditorResult?) =
        _state.update { s -> s.copy(editor = s.editor?.copy(work = null, result = result)) }

    private suspend fun runCatchingWire(key: String, block: suspend () -> EditorResult?): EditorResult? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log("models: call failed (${e::class.simpleName})")
        EditorResult.Failed(mask(e.message ?: e::class.simpleName.orEmpty(), key))
    }
}

/** Never let a key echo back in a message the screen shows or a log line records. */
internal fun mask(message: String, key: String): String =
    if (key.isEmpty()) message else message.replace(key, "••••")

/**
 * The profile writes one save makes, as path ops on the stored section.
 *
 * - `baseURL`: set when the field changed to an address, unset when it was cleared.
 * - pi-ai: a profile that names no key reference gets the derived one when a key is about to be
 *   stored under it; a provider adopted with no key gets an empty profile, which turns it on with
 *   the provider's own sign-in path (an environment key, a cloud credential chain).
 */
internal fun profileOps(row: ProviderRow, editor: EditorState, keyTyped: Boolean): List<SettingsPathOpView> {
    if (row.family == ProviderFamily.Other || editor.profileCommitted) return emptyList()
    val ops = mutableListOf<SettingsPathOpView>()
    val p = editor.profile
    val models = p.override?.let { JsonArray(it.map(ModelDraft::encode)) }
    if (editor.creating) {
        val profile = JsonObject(buildMap {
            put("api", JsonPrimitive(p.api))
            put("baseURL", JsonPrimitive(editor.baseUrlDraft.trim()))
            put("models", models ?: JsonArray(emptyList()))
            if (p.displayName.isNotBlank()) put("displayName", JsonPrimitive(p.displayName.trim()))
            if (keyTyped) put("apiKeyEnv", JsonPrimitive(row.keyRef))
            p.retry?.let { put("retryPolicy", it) }
        })
        return listOf(SettingsPathOpView.Set(row.settingsPath, profile))
    }
    fun changed(key: String, value: JsonElement?) {
        if (p.original[key] == value) return
        ops += if (value == null) SettingsPathOpView.Unset(row.settingsPath + key)
        else SettingsPathOpView.Set(row.settingsPath + key, value)
    }
    // Do not reserialize untouched rows during a key or endpoint edit.
    if (p.override != p.original["models"]?.models()) changed("models", models)
    changed("retryPolicy", p.retry)
    if (row.family == ProviderFamily.PiAi && row.declared) {
        changed("displayName", p.displayName.trim().takeIf(String::isNotEmpty)?.let(::JsonPrimitive))
        if (p.api != row.api) changed("api", p.api?.let(::JsonPrimitive))
    }
    val draft = editor.baseUrlDraft.trim()
    val before = row.baseUrl.orEmpty()
    if (draft != before) {
        ops += if (draft.isEmpty()) SettingsPathOpView.Unset(row.settingsPath + "baseURL")
        else SettingsPathOpView.Set(row.settingsPath + "baseURL", JsonPrimitive(draft))
    }
    if (row.family == ProviderFamily.PiAi) {
        if (row.apiKeyEnv == null && keyTyped) {
            ops += SettingsPathOpView.Set(row.settingsPath + "apiKeyEnv", JsonPrimitive(row.keyRef))
        }
        if (!row.configured && ops.isEmpty()) ops += SettingsPathOpView.Set(row.settingsPath, JsonObject(emptyMap()))
    }
    return ops
}
