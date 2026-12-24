@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.labteto.dshmobile.ui.screens.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.settings.SchemaArray
import com.labteto.dshmobile.core.settings.SchemaConst
import com.labteto.dshmobile.core.settings.SchemaObject
import com.labteto.dshmobile.core.settings.SchemaUnion
import com.labteto.dshmobile.core.wire.dto.ModelSelection
import com.labteto.dshmobile.models.DEFAULT_MODEL
import com.labteto.dshmobile.models.EditorState
import com.labteto.dshmobile.models.EditorWork
import com.labteto.dshmobile.models.GEMINI
import com.labteto.dshmobile.models.ModelDraft
import com.labteto.dshmobile.models.ModelsController
import com.labteto.dshmobile.models.ModelsState
import com.labteto.dshmobile.models.ProfileDraft
import com.labteto.dshmobile.models.ProfileProblem
import com.labteto.dshmobile.models.ProviderDirectory
import com.labteto.dshmobile.models.capacity
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsSearchField
import com.labteto.dshmobile.ui.components.SectionHeader
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Composable
private fun Hint(text: String) = Text(text, style = DsType.small13, color = DsTheme.colors.labelSecondary)

@Composable
private fun Action(label: String, enabled: Boolean = true, active: Boolean? = null, click: () -> Unit) {
    DsButton(
        text = label, onClick = click, enabled = enabled, allowWrap = true, size = DsButtonSize.Small,
        modifier = Modifier.semantics { if (active != null) selected = active },
        variant = when (active) { true -> DsButtonVariant.Primary; false -> DsButtonVariant.Outline; null -> DsButtonVariant.Ghost },
    )
}

@Composable
private fun Field(label: String, text: String, enabled: Boolean, invalid: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = text, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(label) }, singleLine = true, isError = invalid, textStyle = DsType.mono13,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false), colors = fieldColors(), shape = DsShapes.control,
    )
}

@Composable
internal fun ProfileError(problem: ProfileProblem) {
    val message = when (problem) {
        ProfileProblem.Route -> R.string.models_route_hint
        ProfileProblem.Taken -> R.string.models_taken
        ProfileProblem.Endpoint -> R.string.models_endpoint_invalid
        ProfileProblem.Protocol -> R.string.models_protocol
        ProfileProblem.Key -> R.string.models_key_required
        ProfileProblem.MissingModel -> R.string.models_missing_id
        ProfileProblem.Duplicate -> R.string.models_duplicate
        ProfileProblem.Capacity -> R.string.models_capacity_error
        ProfileProblem.Efforts -> R.string.models_effort_error
        ProfileProblem.Retry -> R.string.models_retry_error
    }
    Text(stringResource(message), color = DsTheme.colors.warnLabel, style = DsType.small13)
}

@Composable
internal fun ProviderIdentity(editor: EditorState, enabled: Boolean, controller: ModelsController) {
    val p = editor.profile
    if (editor.creating) SectionHeader(stringResource(R.string.models_custom))
    Field(stringResource(R.string.models_route), p.route, enabled && editor.creating) {
        controller.updateProfile(p.copy(route = it.trim()))
    }
    if (editor.creating) Hint(stringResource(R.string.models_route_hint))
    Field(stringResource(R.string.models_display_name), p.displayName, enabled) {
        controller.updateProfile(p.copy(displayName = it))
    }
    if (p.protocols.isNotEmpty()) {
        Hint(stringResource(R.string.models_protocol))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
            for (api in p.protocols) {
                val label = when (api) {
                    "openai-completions" -> "OpenAI Chat Completions"
                    "openai-responses" -> "OpenAI Responses"
                    "anthropic-messages" -> "Anthropic Messages"
                    GEMINI -> "Google Gemini"
                    else -> api
                }
                Action(label, enabled, p.api == api) { controller.updateProfile(p.copy(api = api)) }
            }
        }
    }
}

@Composable
internal fun DefaultModelPicker(directory: ProviderDirectory, state: ModelsState, controller: ModelsController) {
    val ns = directory.namespaces[DEFAULT_MODEL] ?: return
    val catalog = directory.catalog ?: return
    var expanded by remember { mutableStateOf(false) }
    val current = catalog.default
    val enabled = directory.writable && !state.savingDefault && !state.refreshing
    val activeGroup = catalog.groups.firstOrNull { it.id == current.provider }
    val activeModel = activeGroup?.models?.firstOrNull { it.id == current.model }
    val activeEfforts = activeModel?.reasoning?.efforts.orEmpty()
    val summary = listOfNotNull(
        activeGroup?.name ?: current.provider,
        activeModel?.name ?: current.model,
        current.reasoningEffort,
    ).joinToString(" / ")
    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        SectionHeader(stringResource(R.string.models_default))
        Text(summary, style = DsType.std14Strong, color = DsTheme.colors.labelPrimary)
        if (activeModel == null && catalog.groups.isNotEmpty()) {
            Notice(stringResource(R.string.models_default_unavailable), warning = true)
        }
        if (directory.writable && activeEfforts.isNotEmpty() && !expanded) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                Action(stringResource(R.string.models_inherit), enabled, current.reasoningEffort == null) {
                    if (current.reasoningEffort != null) controller.setDefault(current.copy(reasoningEffort = null))
                }
                for (effort in activeEfforts) {
                    Action(effort.id, enabled, current.reasoningEffort == effort.id) {
                        if (current.reasoningEffort != effort.id) controller.setDefault(current.copy(reasoningEffort = effort.id))
                    }
                }
            }
        }
        if (directory.writable) FlowRow {
            Action(stringResource(if (expanded) R.string.common_done else R.string.models_choose), enabled) { expanded = !expanded }
            if ((ns.user as? JsonObject)?.isNotEmpty() == true) {
                Action(stringResource(R.string.models_reset), enabled) { expanded = false; controller.setDefault(null) }
            }
        }
        if (expanded) {
            var query by remember { mutableStateOf("") }
            DsSearchField(query, { query = it }, stringResource(R.string.common_search))
            val matches = catalog.groups.flatMap { group ->
                group.models.filter { "${group.id} ${group.name} ${it.id} ${it.name}".contains(query.trim(), true) }.map { group to it }
            }
            if (matches.isEmpty()) Hint(stringResource(R.string.models_no_matches))
            Paged(matches, query) { (group, model) ->
                val chosen = current.provider == group.id && current.model == model.id
                val efforts = model.reasoning?.efforts.orEmpty()
                Action("${group.name} / ${model.name}", enabled, chosen) {
                    controller.setDefault(ModelSelection(group.id, model.id))
                    if (efforts.isEmpty()) expanded = false
                }
                if (chosen && efforts.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                    Action(stringResource(R.string.models_inherit), enabled, current.reasoningEffort == null) {
                        if (current.reasoningEffort != null) controller.setDefault(current.copy(reasoningEffort = null))
                        expanded = false
                    }
                    for (effort in efforts) {
                        Action(effort.id, enabled, current.reasoningEffort == effort.id) {
                            controller.setDefault(current.copy(reasoningEffort = effort.id))
                            expanded = false
                        }
                    }
                }
            }
        }
    }
}

/** Bound the number of composed rows for providers with thousands of models. */
@Composable
private fun <T> Paged(items: List<T>, query: String, row: @Composable (T) -> Unit) {
    var page by remember(query) { mutableIntStateOf(0) }
    val last = (items.size - 1).coerceAtLeast(0) / 8
    val current = page.coerceIn(0, last)
    items.drop(current * 8).take(8).forEach { row(it) }
    if (last > 0) Row(verticalAlignment = Alignment.CenterVertically) {
        Action(stringResource(R.string.models_previous), current > 0) { page = current - 1 }
        Hint("${current + 1} / ${last + 1}")
        Action(stringResource(R.string.models_next), current < last) { page = current + 1 }
    }
}

@Composable
internal fun ModelListEditor(editor: EditorState, enabled: Boolean, controller: ModelsController, canDiscover: Boolean, onDiscover: () -> Unit) {
    val p = editor.profile
    var expanded by remember { mutableStateOf(editor.creating) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    val models = p.models
    fun change(rows: List<ModelDraft>?) = controller.updateProfile(p.copy(override = rows))

    HorizontalDivider(color = DsTheme.colors.borderL1)
    Action(stringResource(R.string.models_list_count, models.size), active = expanded) { expanded = !expanded }
    if (!expanded) return
    if (!editor.creating) Hint(stringResource(if (p.override == null) R.string.models_inherited else R.string.models_override))
    FlowRow {
        Action(stringResource(R.string.models_add_model), enabled) {
            change(models + ModelDraft())
            editing = models.size
            query = ""
        }
        if (!editor.creating && p.override != null) Action(stringResource(R.string.models_reset), enabled) {
            change(null)
            editing = null
        }
        if (controller.canCheck()) {
            Action(stringResource(if (editor.work == EditorWork.Checking) R.string.models_checking else R.string.models_discover),
                canDiscover, false, onDiscover)
        }
    }

    val index = editing
    if (index != null && index in models.indices) {
        val row = models[index]
        ModelFields(p, row, enabled) { updated -> change(models.toMutableList().apply { set(index, updated) }) }
        FlowRow {
            Action(stringResource(R.string.common_done), enabled, false) { editing = null }
            fun move(target: Int) {
                change(models.toMutableList().apply { add(target, removeAt(index)) })
                editing = target
            }
            Action(stringResource(R.string.models_up), enabled && index > 0) { move(index - 1) }
            Action(stringResource(R.string.models_down), enabled && index < models.lastIndex) { move(index + 1) }
            Action(stringResource(R.string.common_remove), enabled) {
                change(models.toMutableList().apply { removeAt(index) })
                editing = null
            }
        }
    }
    if (models.size + editor.discovered.size > 5 || query.isNotEmpty()) {
        DsSearchField(query, { query = it }, stringResource(R.string.common_search))
    }
    val selected = models.map { it.id.trim() }.toSet()
    val available = editor.discovered.filter { it.id.trim() !in selected && "${it.id} ${it.name.orEmpty()}".contains(query.trim(), true) }
    if (available.isNotEmpty()) {
        Hint(stringResource(R.string.models_found_count, available.size))
        Action(stringResource(R.string.models_add_all), enabled) { change(models + available.map(p::fromDiscovery)) }
        Paged(available, query) { model ->
            Action("+ " + listOfNotNull(model.id, model.name).distinct().joinToString(" · "), enabled) {
                change(models + p.fromDiscovery(model))
            }
        }
    }
    val matched = models.withIndex().filter { (_, m) -> "${m.id} ${m.name}".contains(query.trim(), true) }
    if (matched.isEmpty() && available.isEmpty() && query.isNotEmpty()) Hint(stringResource(R.string.models_no_matches))
    Paged(matched, query) { (i, model) ->
        Action("${i + 1}. " + listOf(model.id.ifBlank { stringResource(R.string.models_id) }, model.name)
            .filter(String::isNotBlank).distinct().joinToString(" · "), active = editing == i) {
            editing = if (editing == i) null else i
        }
    }
}

@Composable
private fun ModelFields(profile: ProfileDraft, model: ModelDraft, enabled: Boolean, change: (ModelDraft) -> Unit) {
    Field(stringResource(R.string.models_id), model.id, enabled, model.id.isBlank()) { change(model.copy(id = it)) }
    Field(stringResource(R.string.models_display_name), model.name, enabled) { change(model.copy(name = it)) }
    Field(stringResource(R.string.models_context), model.contextWindow, enabled,
        model.contextWindow.isNotBlank() && capacity(model.contextWindow) == null) { change(model.copy(contextWindow = it)) }
    Field(stringResource(R.string.models_output), model.maxTokens, enabled,
        model.maxTokens.isNotBlank() && capacity(model.maxTokens) == null) { change(model.copy(maxTokens = it)) }
    Hint(stringResource(R.string.models_capacity_hint))
    val inputKey = profile.inputKey
    if (inputKey != null && profile.modalities.isNotEmpty()) {
        Hint(stringResource(R.string.models_modalities))
        val inputs = model.extras[inputKey] as? JsonArray
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
            Action(stringResource(R.string.models_inherit), enabled, inputs == null) { change(model.field(inputKey, null)) }
            for (type in profile.modalities) {
                val value = JsonPrimitive(type)
                val has = value in inputs.orEmpty()
                Action(type, enabled, has) {
                    val next = if (has) inputs.orEmpty() - value else inputs.orEmpty() + value
                    change(model.field(inputKey, next.takeIf { it.isNotEmpty() }?.let(::JsonArray)))
                }
            }
        }
    }
    val levels = profile.levels
    if (levels.isEmpty()) return
    val efforts = model.extras["reasoningEfforts"]
    val mapping = (efforts as? JsonObject).orEmpty()
    fun setEfforts(next: JsonElement?) = change(model.field("reasoningEfforts", next))
    Hint(stringResource(R.string.models_reasoning_effort))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        Action(stringResource(R.string.models_inherit), enabled, efforts == null) { setEfforts(null) }
        Action(stringResource(R.string.models_disable), enabled, efforts == JsonPrimitive(false)) { setEfforts(JsonPrimitive(false)) }
        for (level in levels) {
            Action(level, enabled, level in mapping) {
                val next = if (level in mapping) mapping - level
                    else mapping + (level to if (level == "off") JsonNull else JsonPrimitive(level))
                setEfforts(next.takeIf { it.isNotEmpty() }?.let(::JsonObject))
            }
        }
    }
    if (profile.api != GEMINI) for ((level, wire) in mapping) {
        val value = (wire as? JsonPrimitive)?.contentOrNull.orEmpty()
        Field(stringResource(R.string.models_wire_level, level), value, enabled, value.isBlank() && level != "off") {
            val next = if (level == "off" && it.isBlank()) JsonNull else JsonPrimitive(it)
            setEfforts(JsonObject(mapping + (level to next)))
        }
    }
}

private fun JsonObject.withField(name: String, value: JsonElement?) =
    JsonObject(if (value == null) this - name else this + (name to value))

@Composable
internal fun RetryEditor(profile: ProfileDraft, enabled: Boolean, controller: ModelsController) {
    val modes = profile.retryModes
    if (modes.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Action(stringResource(R.string.models_retry), active = expanded) { expanded = !expanded }
    if (!expanded) return
    val policy = profile.retry
    val mode = (policy?.get("mode") as? JsonPrimitive)?.contentOrNull
    fun update(next: JsonObject?) = controller.updateProfile(profile.copy(retry = next))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        Action(stringResource(R.string.models_inherit), enabled, policy == null) { update(null) }
        for (choice in modes.keys) {
            Action(choice, enabled, choice == mode) {
                if (choice != mode) update(JsonObject(mapOf("mode" to JsonPrimitive(choice))))
            }
        }
    }
    val branch = modes[mode] ?: return
    if (policy == null) return
    if (mode == "always") Notice(stringResource(R.string.models_retry_always), warning = true)
    if ("maxRetries" in branch.fields) {
        RetryNumber(stringResource(R.string.models_max_retries), policy, branch, "maxRetries", mode, enabled, ::update)
    }
    val backoff = branch.fields["backoff"] as? SchemaObject
    if (backoff != null) {
        val values = policy["backoff"] as? JsonObject ?: JsonObject(emptyMap())
        for ((key, label) in listOf("initialDelayMs" to R.string.models_initial_delay,
            "maxDelayMs" to R.string.models_max_delay, "jitterRatio" to R.string.models_jitter)) {
            if (key in backoff.fields) RetryNumber(stringResource(label), values, backoff, key, mode, enabled) {
                update(policy.withField("backoff", it.takeIf { obj -> obj.isNotEmpty() }))
            }
        }
    }
    val codes = branch.fields["retryableCodes"] as? SchemaArray ?: return
    val options = (codes.inner as? SchemaUnion)?.members.orEmpty().mapNotNull { (it as? SchemaConst)?.value as? JsonPrimitive }
    val selected = (policy["retryableCodes"] ?: codes.meta.default) as? JsonArray ?: return
    Hint(stringResource(R.string.models_retry_codes))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        for (code in options) Action(code.content, enabled, code in selected) {
            val next = if (code in selected) selected - code else selected + code
            update(policy.withField("retryableCodes", JsonArray(next)))
        }
    }
}

@Composable
private fun RetryNumber(label: String, policy: JsonObject, schema: SchemaObject, key: String, mode: String?, enabled: Boolean, update: (JsonObject) -> Unit) {
    val default = (schema.fields[key]?.meta?.default as? JsonPrimitive)?.contentOrNull
    val value = (policy[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
    var draft by remember(key, schema, mode) { mutableStateOf(value) }
    Field(if (default == null) label else "$label ($default)", draft, enabled) { text ->
        draft = text
        val number = if (key == "maxRetries") text.toLongOrNull()?.let { JsonPrimitive(it) }
            else text.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { JsonPrimitive(it) }
        update(policy.withField(key, if (text.isBlank()) null else number ?: JsonPrimitive(text)))
    }
}
