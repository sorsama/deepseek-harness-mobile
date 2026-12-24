package com.labteto.dshmobile.ui.screens.models

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.wire.dto.ModelProviderGroup
import com.labteto.dshmobile.core.wire.dto.ModelSelection
import com.labteto.dshmobile.models.DEFAULT_MODEL
import com.labteto.dshmobile.models.ModelsController
import com.labteto.dshmobile.models.ModelsState
import com.labteto.dshmobile.models.ProviderDirectory
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.DsSearchField
import com.labteto.dshmobile.ui.components.DsSegment
import com.labteto.dshmobile.ui.components.DsSegmented
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.theme.DsAnimations
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import kotlinx.serialization.json.JsonObject

private const val AUTO_EFFORT_KEY = ""

/** Keep routes intact even when two providers advertise models with the same name or ID. */
internal fun List<ModelProviderGroup>.matchingModels(query: String): List<ModelProviderGroup> {
    val terms = query.trim().split(Regex("\\s+"))
    return mapNotNull { group ->
        val models = group.models.filter { model ->
            terms.all { term ->
                group.id.contains(term, true) || group.name.contains(term, true) ||
                    model.id.contains(term, true) || model.name.contains(term, true)
            }
        }
        if (models.isEmpty()) null else group.copy(models = models)
    }
}

/** One draft and one write for both model and effort. A null draft explicitly resets the override. */
@Composable
internal fun DefaultModelPicker(
    directory: ProviderDirectory,
    state: ModelsState,
    controller: ModelsController,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
) {
    val catalog = directory.catalog ?: return
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<ModelSelection?>(catalog.default) }
    var submitted by remember { mutableStateOf(false) }
    val canReset = (directory.namespaces[DEFAULT_MODEL]?.user as? JsonObject)?.isNotEmpty() == true
    val enabled = directory.writable && !state.savingDefault && !state.refreshing
    val groups = remember(catalog, query) { catalog.groups.matchingModels(query) }
    val selection = draft
    val provider = catalog.groups.find { it.id == selection?.provider }
    val chosen = provider?.models?.find { it.id == selection?.model }
    val efforts = chosen?.reasoning?.efforts.orEmpty()

    LaunchedEffect(submitted, state.savingDefault) {
        if (submitted && !state.savingDefault) {
            submitted = false
            if (state.refreshError == null) onSaved() else {
                haptics.reject()
                list.scrollToItem(0)
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        DsSearchField(
            query, { query = it; list.requestScrollToItem(0) }, stringResource(R.string.models_search_models),
            modifier = Modifier.padding(vertical = DsSpacing.small),
        )
        LazyColumn(
            modifier = Modifier.weight(1f), state = list,
            contentPadding = PaddingValues(bottom = DsSpacing.comfortable),
        ) {
            state.refreshError?.let {
                item {
                    Box(Modifier.padding(bottom = DsSpacing.small)) {
                        Notice(it, warning = true)
                    }
                }
            }
            if (canReset && query.isBlank()) item(key = "reset") {
                val resetSelected = selection == null
                val resetFill by animateColorAsState(
                    if (resetSelected) colors.accentTertiary else colors.bgLayer1,
                    animationSpec = DsAnimations.tabSwapColor,
                    label = "resetRowFill",
                )
                val resetStroke by animateColorAsState(
                    if (resetSelected) colors.accentBorder else colors.borderL2,
                    animationSpec = DsAnimations.tabSwapColor,
                    label = "resetRowStroke",
                )
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = DsSpacing.xsmall),
                    shape = DsShapes.block,
                    color = resetFill,
                    border = BorderStroke(1.dp, resetStroke),
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .heightIn(min = DsSpacing.touchTarget)
                            .selectable(resetSelected, enabled, Role.RadioButton) {
                                focus.clearFocus()
                                haptics.selection()
                                draft = null
                            }
                            .padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                    ) {
                        Box(
                            Modifier.size(32.dp)
                                .clip(DsShapes.control)
                                .background(if (resetSelected) colors.bgLayer1 else colors.bgLayer2)
                                .border(1.dp, if (resetSelected) colors.accentBorder else colors.borderL2, DsShapes.control),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                FeatherIcons.RefreshCw, null, Modifier.size(16.dp),
                                tint = if (resetSelected) colors.accent else colors.labelSecondary,
                            )
                        }
                        Text(
                            stringResource(R.string.models_reset),
                            Modifier.weight(1f),
                            style = DsType.rowTitle,
                            color = colors.labelPrimary,
                        )
                        PickerRadioMark(selected = resetSelected)
                    }
                }
            }
            if (groups.isEmpty()) item {
                Text(
                    stringResource(if (query.isBlank()) R.string.models_picker_none else R.string.models_no_matches),
                    Modifier.padding(vertical = DsSpacing.comfortable), style = DsType.body15, color = colors.labelSecondary,
                )
            }
            groups.forEach { group ->
                item(key = "group/${group.id}") {
                    Row(
                        Modifier.padding(top = DsSpacing.large, bottom = DsSpacing.small, start = DsSpacing.tiny)
                            .semantics(mergeDescendants = true) { heading() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        ProviderMark(group.name, group.id, size = 24.dp)
                        Text(group.name.uppercase(), style = DsType.label12, color = colors.labelTertiary)
                    }
                }
                itemsIndexed(group.models, key = { _, model -> "model/${group.id}/${model.id}" }) { index, model ->
                    val selected = selection?.provider == group.id && selection.model == model.id
                    val rowFill by animateColorAsState(
                        if (selected) colors.accentTertiary else colors.bgLayer1,
                        animationSpec = DsAnimations.tabSwapColor,
                        label = "pickerRowFill",
                    )
                    Column(Modifier.groupRow(index, group.models.size, background = rowFill)) {
                        if (index != 0) HorizontalDivider(Modifier.padding(horizontal = 1.dp), color = colors.borderL1)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = DsSpacing.touchTarget)
                                .selectable(selected, enabled, Role.RadioButton) {
                                    focus.clearFocus()
                                    haptics.selection()
                                    if (!selected) draft = ModelSelection(group.id, model.id)
                                }.padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(model.name, style = DsType.base16Strong, color = colors.labelPrimary)
                                if (model.name != model.id) {
                                    Text(
                                        model.id,
                                        style = DsType.mono12,
                                        color = colors.labelSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                model.description?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        it,
                                        Modifier.padding(top = 2.dp),
                                        style = DsType.small13,
                                        color = colors.labelSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            PickerRadioMark(selected = selected)
                        }
                        if (selected && efforts.isNotEmpty()) {
                            Column(
                                Modifier.padding(
                                    start = DsSpacing.comfortable,
                                    end = DsSpacing.comfortable,
                                    bottom = DsSpacing.comfortable,
                                ),
                                verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
                            ) {
                                Text(
                                    stringResource(R.string.models_reasoning_effort).uppercase(),
                                    style = DsType.label12,
                                    color = colors.labelSecondary,
                                )
                                val autoLabel = stringResource(R.string.models_auto)
                                val segments = remember(efforts, autoLabel) {
                                    listOf(DsSegment(AUTO_EFFORT_KEY, autoLabel)) + efforts.map { DsSegment(it.id, it.name) }
                                }
                                DsSegmented(
                                    segments = segments,
                                    selectedKey = selection.reasoningEffort ?: AUTO_EFFORT_KEY,
                                    onSelect = { picked ->
                                        draft = selection.copy(reasoningEffort = picked.ifEmpty { null })
                                    },
                                    enabled = enabled,
                                    minSegmentHeight = 36.dp,
                                    scrollFadeColor = colors.accentTertiary,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                efforts.find { it.id == selection.reasoningEffort }?.description?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = DsType.small13, color = colors.labelSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (selection != catalog.default) {
            val summary = if (selection == null) stringResource(R.string.models_reset)
            else listOfNotNull(
                provider?.name,
                chosen?.name ?: selection.model,
                selection.reasoningEffort?.let { id -> efforts.find { it.id == id }?.name ?: id },
            ).joinToString(" · ")
            Row(
                Modifier.fillMaxWidth().padding(top = DsSpacing.small, bottom = DsSpacing.tiny),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
            ) {
                Icon(DsIcons.Check, null, Modifier.size(15.dp), tint = colors.accent)
                Text(
                    summary,
                    style = DsType.small13Strong,
                    color = colors.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SaveBar(
            saving = state.savingDefault,
            busy = state.savingDefault,
            onCancel = onCancel,
            enabled = enabled && selection != catalog.default && (if (selection == null) canReset else chosen != null),
            onSave = {
                focus.clearFocus()
                submitted = true
                controller.setDefault(selection)
            },
        )
    }
}

/** Matches the chat Model sheet's filled accent check so selection affords tapping before a tap. */
@Composable
internal fun PickerRadioMark(selected: Boolean) {
    val colors = DsTheme.colors
    val fill by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.bgLayer2,
        animationSpec = DsAnimations.tabSwapColor,
        label = "pickerBadgeFill",
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.borderL3,
        animationSpec = DsAnimations.tabSwapColor,
        label = "pickerBadgeStroke",
    )
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, stroke, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                DsIcons.Check,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
