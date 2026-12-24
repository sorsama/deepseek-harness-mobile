@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.labteto.dshmobile.ui.screens.models

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.settings.SchemaArray
import com.labteto.dshmobile.core.settings.SchemaConst
import com.labteto.dshmobile.core.settings.SchemaObject
import com.labteto.dshmobile.core.settings.SchemaUnion
import com.labteto.dshmobile.models.EditorState
import com.labteto.dshmobile.models.EditorWork
import com.labteto.dshmobile.models.GEMINI
import com.labteto.dshmobile.models.ModelDraft
import com.labteto.dshmobile.models.ModelsController
import com.labteto.dshmobile.models.ProfileDraft
import com.labteto.dshmobile.models.ProfileProblem
import com.labteto.dshmobile.models.capacity
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.DsSearchField
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.clickable
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.theme.DsAnimations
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
internal fun Action(
    label: String,
    enabled: Boolean = true,
    active: Boolean? = null,
    icon: ImageVector? = null,
    click: () -> Unit,
) {
    DsButton(
        text = label,
        onClick = click,
        enabled = enabled,
        icon = icon,
        allowWrap = true,
        size = DsButtonSize.Small,
        modifier = Modifier.minimumInteractiveComponentSize().semantics { if (active != null) selected = active },
        variant = when (active) {
            true -> DsButtonVariant.Primary
            false -> DsButtonVariant.Outline
            null -> DsButtonVariant.Ghost
        },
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
internal fun ProfileError(problem: ProfileProblem, warning: Boolean = true) {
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
    Text(
        stringResource(message),
        color = if (warning) DsTheme.colors.warnLabel else DsTheme.colors.labelSecondary,
        style = DsType.small13,
    )
}

@Composable
internal fun ProviderIdentity(editor: EditorState, enabled: Boolean, controller: ModelsController) {
    val p = editor.profile
    val colors = DsTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.borderL2),
    ) {
        Column(
            Modifier.padding(DsSpacing.comfortable),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.medium),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                Field(stringResource(R.string.models_route), p.route, enabled && editor.creating) {
                    controller.updateProfile(p.copy(route = it.trim()))
                }
                if (editor.creating) Hint(stringResource(R.string.models_route_hint))
            }
            Field(stringResource(R.string.models_display_name), p.displayName, enabled) {
                controller.updateProfile(p.copy(displayName = it))
            }
        }
    }
    if (p.protocols.isNotEmpty()) {
        var open by remember { mutableStateOf(false) }
        fun protocolName(api: String) = when (api) {
            "openai-completions" -> "OpenAI Chat Completions"
            "openai-responses" -> "OpenAI Responses"
            "anthropic-messages" -> "Anthropic Messages"
            GEMINI -> "Google Gemini"
            else -> api
        }
        SettingsDisclosureCard(
            title = stringResource(R.string.models_protocol),
            icon = FeatherIcons.Code,
            expanded = open,
            detail = p.api?.let(::protocolName),
            onToggle = { open = !open },
            bodyPadding = false,
        ) {
            p.protocols.forEachIndexed { index, api ->
                val isSelected = p.api == api
                if (index > 0) HorizontalDivider(color = colors.borderL1)
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = DsSpacing.touchTarget)
                        .background(if (isSelected) colors.accentTertiary else colors.bgLayer1)
                        .selectable(isSelected, enabled, Role.RadioButton) {
                            controller.updateProfile(p.copy(api = api))
                            open = false
                        }
                        .padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                ) {
                    Text(protocolName(api), Modifier.weight(1f), style = DsType.rowTitle, color = colors.labelPrimary)
                    PickerRadioMark(selected = isSelected)
                }
            }
        }
    }
}

/**
 * A cohesive expandable section card: hairline border, smooth chevron rotation and animated body
 * inside the same container so expanded controls never float loose on the page background.
 */
@Composable
internal fun SettingsDisclosureCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    detail: String? = null,
    bodyPadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DsAnimations.chevron,
        label = "disclosureChevron",
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.borderL2),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) { haptics.tap(); onToggle() }
                    .semantics {
                        if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
                    }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
            ) {
                Icon(icon, null, Modifier.size(19.dp), tint = colors.labelSecondary)
                Column(Modifier.weight(1f)) {
                    Text(title, style = DsType.rowTitle, color = colors.labelPrimary)
                    if (detail != null) {
                        Text(
                            detail,
                            style = DsType.small13,
                            color = colors.labelSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    DsIcons.ExpandMore,
                    null,
                    Modifier.size(20.dp).rotate(chevronRotation),
                    tint = colors.labelSecondary,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(DsAnimations.fade) + expandVertically(DsAnimations.expand),
                exit = fadeOut(DsAnimations.fade) + shrinkVertically(DsAnimations.expand),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.borderL1)
                    if (bodyPadding) {
                        Column(
                            Modifier.fillMaxWidth().padding(DsSpacing.comfortable),
                            verticalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                            content = content,
                        )
                    } else {
                        Column(Modifier.fillMaxWidth(), content = content)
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
    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
        items.drop(current * 8).take(8).forEach { row(it) }
    }
    if (last > 0) FlowRow(
        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
        verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Action(stringResource(R.string.models_previous), current > 0, active = false) { page = current - 1 }
        Hint("${current + 1} / ${last + 1}")
        Action(stringResource(R.string.models_next), current < last, active = false) { page = current + 1 }
    }
}

@Composable
internal fun ModelListEditor(
    editor: EditorState,
    enabled: Boolean,
    controller: ModelsController,
    canDiscover: Boolean,
    onDiscover: () -> Unit,
) {
    val p = editor.profile
    val colors = DsTheme.colors
    var expanded by remember { mutableStateOf(editor.creating) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    val models = p.models
    fun change(rows: List<ModelDraft>?) = controller.updateProfile(p.copy(override = rows))

    SettingsDisclosureCard(
        title = stringResource(R.string.models_list_count, models.size),
        icon = FeatherIcons.Layers,
        expanded = expanded,
        onToggle = { expanded = !expanded },
    ) {
        if (!editor.creating) {
            Hint(stringResource(if (p.override == null) R.string.models_inherited else R.string.models_override))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
        ) {
            Action(
                stringResource(R.string.models_add_model),
                enabled = enabled,
                active = false,
                icon = DsIcons.Add,
            ) {
                change(models + ModelDraft())
                editing = models.size
                query = ""
            }
            if (controller.canCheck()) {
                Action(
                    stringResource(if (editor.work == EditorWork.Checking) R.string.models_checking else R.string.models_discover),
                    enabled = canDiscover,
                    active = false,
                    icon = FeatherIcons.Search,
                    click = onDiscover,
                )
            }
            if (!editor.creating && p.override != null) {
                Action(stringResource(R.string.models_reset), enabled = enabled) {
                    change(null)
                    editing = null
                }
            }
        }

        val index = editing
        if (index != null && index in models.indices) {
            val row = models[index]
            Column(
                Modifier.fillMaxWidth()
                    .clip(DsShapes.control)
                    .background(colors.bgLayer2)
                    .border(1.dp, colors.accentBorder, DsShapes.control)
                    .padding(DsSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
            ) {
                ModelFields(p, row, enabled) { updated -> change(models.toMutableList().apply { set(index, updated) }) }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    Action(stringResource(R.string.common_done), enabled, active = true) { editing = null }
                    fun move(target: Int) {
                        change(models.toMutableList().apply { add(target, removeAt(index)) })
                        editing = target
                    }
                    Action(stringResource(R.string.models_up), enabled && index > 0, active = false) { move(index - 1) }
                    Action(stringResource(R.string.models_down), enabled && index < models.lastIndex, active = false) { move(index + 1) }
                    DsButton(
                        text = stringResource(R.string.common_remove),
                        onClick = {
                            change(models.toMutableList().apply { removeAt(index) })
                            editing = null
                        },
                        enabled = enabled,
                        variant = DsButtonVariant.Danger,
                        size = DsButtonSize.Small,
                        allowWrap = true,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
        }
        if (models.size + editor.discovered.size > 5 || query.isNotEmpty()) {
            DsSearchField(query, { query = it }, stringResource(R.string.models_search_models))
        }
        val selectedIds = models.map { it.id.trim() }.toSet()
        val available = editor.discovered.filter {
            it.id.trim() !in selectedIds && "${it.id} ${it.name.orEmpty()}".contains(query.trim(), true)
        }
        if (available.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Hint(stringResource(R.string.models_found_count, available.size))
                Action(stringResource(R.string.models_add_all), enabled) {
                    change(models + available.map(p::fromDiscovery))
                }
            }
            Paged(available, query) { model ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(DsShapes.control)
                        .background(colors.bgLayer2)
                        .border(1.dp, colors.borderL2, DsShapes.control)
                        .clickable(enabled = enabled, role = Role.Button) {
                            change(models + p.fromDiscovery(model))
                        }
                        .heightIn(min = DsSpacing.touchTarget)
                        .padding(horizontal = DsSpacing.medium, vertical = DsSpacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(model.name?.takeIf { it.isNotBlank() } ?: model.id, style = DsType.std14Strong, color = colors.labelPrimary)
                        if (!model.name.isNullOrBlank() && model.name != model.id) {
                            Text(model.id, style = DsType.mono12, color = colors.labelSecondary)
                        }
                    }
                    Icon(DsIcons.Add, null, Modifier.size(18.dp), tint = colors.accent)
                }
            }
        }
        val matched = models.withIndex().filter { (_, m) -> "${m.id} ${m.name}".contains(query.trim(), true) }
        if (matched.isEmpty() && available.isEmpty() && query.isNotEmpty()) Hint(stringResource(R.string.models_no_matches))
        if (matched.isNotEmpty()) {
            Paged(matched, query) { (i, model) ->
                val isEditing = editing == i
                Row(
                    Modifier.fillMaxWidth()
                        .clip(DsShapes.control)
                        .background(if (isEditing) colors.accentTertiary else colors.bgLayer2)
                        .border(1.dp, if (isEditing) colors.accentBorder else colors.borderL2, DsShapes.control)
                        .clickable(enabled = enabled, role = Role.Button) {
                            editing = if (isEditing) null else i
                        }
                        .semantics { selected = isEditing }
                        .heightIn(min = DsSpacing.touchTarget)
                        .padding(horizontal = DsSpacing.medium, vertical = DsSpacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    Text("${i + 1}", style = DsType.mono12, color = colors.labelSecondary)
                    Column(Modifier.weight(1f)) {
                        val primary = model.name.ifBlank { model.id.ifBlank { stringResource(R.string.models_id) } }
                        Text(primary, style = DsType.std14Strong, color = colors.labelPrimary)
                        if (model.name.isNotBlank() && model.id.isNotBlank() && model.name != model.id) {
                            Text(model.id, style = DsType.mono12, color = colors.labelSecondary)
                        }
                    }
                    Icon(
                        if (isEditing) DsIcons.KeyboardArrowUp else DsIcons.ExpandMore,
                        null,
                        Modifier.size(18.dp),
                        tint = if (isEditing) colors.accent else colors.labelSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelFields(profile: ProfileDraft, model: ModelDraft, enabled: Boolean, change: (ModelDraft) -> Unit) {
    Field(stringResource(R.string.models_id), model.id, enabled, model.id.isBlank()) { change(model.copy(id = it)) }
    Field(stringResource(R.string.models_display_name), model.name, enabled) { change(model.copy(name = it)) }
    Field(
        stringResource(R.string.models_context),
        model.contextWindow,
        enabled,
        model.contextWindow.isNotBlank() && capacity(model.contextWindow) == null,
    ) { change(model.copy(contextWindow = it)) }
    Field(
        stringResource(R.string.models_output),
        model.maxTokens,
        enabled,
        model.maxTokens.isNotBlank() && capacity(model.maxTokens) == null,
    ) { change(model.copy(maxTokens = it)) }
    Hint(stringResource(R.string.models_capacity_hint))
    val inputKey = profile.inputKey
    if (inputKey != null && profile.modalities.isNotEmpty()) {
        Hint(stringResource(R.string.models_modalities))
        val inputs = model.extras[inputKey] as? JsonArray
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
        ) {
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
        verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
    ) {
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
    val policy = profile.retry
    val mode = (policy?.get("mode") as? JsonPrimitive)?.contentOrNull
    fun update(next: JsonObject?) = controller.updateProfile(profile.copy(retry = next))

    SettingsDisclosureCard(
        title = stringResource(R.string.models_retry),
        icon = FeatherIcons.RefreshCw,
        expanded = expanded,
        detail = if (expanded) null else mode ?: stringResource(R.string.models_inherit),
        onToggle = { expanded = !expanded },
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
        ) {
            Action(stringResource(R.string.models_inherit), enabled, policy == null) { update(null) }
            for (choice in modes.keys) {
                Action(choice, enabled, choice == mode) {
                    if (choice != mode) update(JsonObject(mapOf("mode" to JsonPrimitive(choice))))
                }
            }
        }
        val branch = modes[mode] ?: return@SettingsDisclosureCard
        if (policy == null) return@SettingsDisclosureCard
        if (mode == "always") Notice(stringResource(R.string.models_retry_always), warning = true)
        if ("maxRetries" in branch.fields) {
            RetryNumber(stringResource(R.string.models_max_retries), policy, branch, "maxRetries", mode, enabled, ::update)
        }
        val backoff = branch.fields["backoff"] as? SchemaObject
        if (backoff != null) {
            val values = policy["backoff"] as? JsonObject ?: JsonObject(emptyMap())
            for ((key, label) in listOf(
                "initialDelayMs" to R.string.models_initial_delay,
                "maxDelayMs" to R.string.models_max_delay,
                "jitterRatio" to R.string.models_jitter,
            )) {
                if (key in backoff.fields) RetryNumber(stringResource(label), values, backoff, key, mode, enabled) {
                    update(policy.withField("backoff", it.takeIf { obj -> obj.isNotEmpty() }))
                }
            }
        }
        val codes = branch.fields["retryableCodes"] as? SchemaArray ?: return@SettingsDisclosureCard
        val options = (codes.inner as? SchemaUnion)?.members.orEmpty().mapNotNull { (it as? SchemaConst)?.value as? JsonPrimitive }
        val selected = (policy["retryableCodes"] ?: codes.meta.default) as? JsonArray ?: return@SettingsDisclosureCard
        Hint(stringResource(R.string.models_retry_codes))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
        ) {
            for (code in options) Action(code.content, enabled, code in selected) {
                val next = if (code in selected) selected - code else selected + code
                update(policy.withField("retryableCodes", JsonArray(next)))
            }
        }
    }
}

@Composable
private fun RetryNumber(
    label: String,
    policy: JsonObject,
    schema: SchemaObject,
    key: String,
    mode: String?,
    enabled: Boolean,
    update: (JsonObject) -> Unit,
) {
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
