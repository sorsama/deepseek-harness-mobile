package com.labteto.dshmobile.ui.screens.harnesssettings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.settings.AgentPresetsState
import com.labteto.dshmobile.core.settings.AllowedRoute
import com.labteto.dshmobile.core.settings.CatalogState
import com.labteto.dshmobile.core.settings.FieldId
import com.labteto.dshmobile.core.settings.HarnessSettingsController
import com.labteto.dshmobile.core.settings.HarnessSettingsState
import com.labteto.dshmobile.core.settings.ModelCandidate
import com.labteto.dshmobile.core.settings.ModelListView
import com.labteto.dshmobile.core.settings.PermissionCatalogState
import com.labteto.dshmobile.core.settings.RouteToggle
import com.labteto.dshmobile.core.settings.SettingsField
import com.labteto.dshmobile.core.settings.SettingsNamespaces
import com.labteto.dshmobile.core.settings.SettingsPage
import com.labteto.dshmobile.core.settings.WebProvidersState
import com.labteto.dshmobile.core.settings.WebSearchRules
import com.labteto.dshmobile.core.settings.allowedRoutes
import com.labteto.dshmobile.core.settings.currentDefaultAgentPreset
import com.labteto.dshmobile.core.settings.currentDefaultPermission
import com.labteto.dshmobile.core.settings.defaultModelCandidates
import com.labteto.dshmobile.core.settings.defaultPermissionOptions
import com.labteto.dshmobile.core.settings.defaultSubagentRoute
import com.labteto.dshmobile.core.settings.hasSubagentDefaultModel
import com.labteto.dshmobile.core.settings.modelListView
import com.labteto.dshmobile.core.settings.modelSelectionEnabled
import com.labteto.dshmobile.core.settings.modelSelectionSwitchOps
import com.labteto.dshmobile.core.settings.modelSwitchBlocked
import com.labteto.dshmobile.core.settings.overriddenKeys
import com.labteto.dshmobile.core.settings.parseRoute
import com.labteto.dshmobile.core.settings.parseRoutes
import com.labteto.dshmobile.core.settings.permissionNamespace
import com.labteto.dshmobile.core.settings.routeJson
import com.labteto.dshmobile.core.settings.routeToggle
import com.labteto.dshmobile.core.settings.settingsFields
import com.labteto.dshmobile.core.settings.shellNamespace
import com.labteto.dshmobile.core.settings.subagentDefaultOps
import com.labteto.dshmobile.core.wire.dto.FULL_ACCESS_PRESET
import com.labteto.dshmobile.core.wire.dto.SettingsPathOpView
import com.labteto.dshmobile.models.ModelsRequest
import com.labteto.dshmobile.ui.components.DsCard
import com.labteto.dshmobile.ui.components.DsPill
import com.labteto.dshmobile.ui.components.SectionHeader
import com.labteto.dshmobile.ui.components.ToggleRow
import com.labteto.dshmobile.ui.screens.main.FeatureProgress
import com.labteto.dshmobile.ui.screens.main.FullAccessConfirmDialog
import com.labteto.dshmobile.ui.screens.main.PermissionCard
import com.labteto.dshmobile.ui.screens.main.displayDescription
import com.labteto.dshmobile.ui.screens.main.displayName
import com.labteto.dshmobile.ui.screens.main.technicalDisplay
import com.labteto.dshmobile.ui.screens.models.ModelSetupViewModel
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/**
 * The body of one page. Known pages handle multi-namespace rules (web search and fetch providers,
 * subagent default model and allowlist, permission and agent-preset defaults); generic pages render
 * schema-described fields grouped by nested object path.
 */
@Composable
internal fun SettingsPageBody(
    page: SettingsPage,
    state: HarnessSettingsState,
    controller: HarnessSettingsController,
    hostLabel: String,
) {
    when (page) {
        SettingsPage.AgentLoop -> KnownSection(SettingsNamespaces.AGENT_LOOP, listOf("maxParallelToolCalls"), state, controller, hostLabel)
        SettingsPage.SessionLog -> KnownSection(SettingsNamespaces.SESSION_LOG, listOf("enabled"), state, controller, hostLabel)
        SettingsPage.Shell -> shellNamespace(state.namespaces.keys)?.let {
            KnownSection(it, listOf("timeoutMs", "maxOutputBytes"), state, controller, hostLabel)
        }
        SettingsPage.Subagents -> SubagentsBody(state, controller, hostLabel)
        SettingsPage.WebSearch -> WebSearchBody(state, controller, hostLabel)
        SettingsPage.Permissions -> PermissionsBody(state, controller)
        SettingsPage.AgentPresets -> AgentPresetsBody(state, controller)
        // DeepSeek sign-in is not a settings namespace and has its own page, AccountPageScreen.
        SettingsPage.Account -> Unit
        is SettingsPage.Generic -> GenericBody(page.ns, state, controller, hostLabel)
    }
}

/** Some fields of one namespace, in a card, in the order given. A field the harness does not carry is left out. */
@Composable
private fun KnownSection(
    ns: String,
    keys: List<String>,
    state: HarnessSettingsState,
    controller: HarnessSettingsController,
    hostLabel: String,
) {
    val row = state.namespaces[ns] ?: return
    val fields = remember(row) { settingsFields(row).associateBy { it.key } }
    val shown = keys.mapNotNull { fields[it] }
    if (shown.isEmpty()) return
    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable)) {
        shown.forEach { field ->
            SettingsFieldControl(field, knownFieldText(ns, field.key) ?: fallbackFieldText(field), state, controller, hostLabel)
        }
    }
}

@Composable
private fun GenericBody(ns: String, state: HarnessSettingsState, controller: HarnessSettingsController, hostLabel: String) {
    val row = state.namespaces[ns] ?: return
    val fields = remember(row) { settingsFields(row) }
    val groups = remember(fields) { groupGenericFields(fields) }
    groups.forEach { (groupName, groupFields) ->
        if (groupName != null) SectionHeader(groupName)
        DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable)) {
            groupFields.forEach { field ->
                SettingsFieldControl(field, knownFieldText(ns, field.key) ?: fallbackFieldText(field), state, controller, hostLabel)
            }
        }
    }
}

/** Group consecutive fields sharing the same nested object heading without reordering declarations. */
private fun groupGenericFields(fields: List<SettingsField>): List<Pair<String?, List<SettingsField>>> {
    val out = mutableListOf<Pair<String?, MutableList<SettingsField>>>()
    for (field in fields) {
        val last = out.lastOrNull()
        if (last != null && last.first == field.group) last.second += field
        else out += field.group to mutableListOf(field)
    }
    return out
}

// ----------------------------------------------------------------------------------- web search

@Composable
private fun WebSearchBody(state: HarnessSettingsState, controller: HarnessSettingsController, hostLabel: String) {
    val colors = DsTheme.colors
    val web = state.namespaces[SettingsNamespaces.WEB]
    val apiRow = state.namespaces[SettingsNamespaces.WEB_API]
    val legacyRow = state.namespaces[SettingsNamespaces.WEB_SEARCH]
    val apiFields = remember(apiRow) { apiRow?.let { settingsFields(it).associateBy { f -> f.key } }.orEmpty() }
    val legacyFields = remember(legacyRow) { legacyRow?.let { settingsFields(it).associateBy { f -> f.key } }.orEmpty() }
    val billsByChoice = WebSearchRules.billsByChoice(apiFields.keys)
    val languages = rememberActiveLanguageTags()

    LaunchedEffect(web != null) { if (web != null) controller.loadWebProviders() }

    if (web == null) {
        // Legacy deployment without `web`: edit `web-search-deepseek` directly.
        DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable)) {
            WebSearchKey(SettingsNamespaces.WEB_SEARCH, state, controller, hostLabel)
            WebSearchRules.sectionFieldKeys(searchApi = false).forEach { key ->
                legacyFields[key]?.let { field ->
                    SettingsFieldControl(field, knownFieldText(SettingsNamespaces.WEB_SEARCH, key) ?: fallbackFieldText(field), state, controller, hostLabel)
                }
            }
        }
        if (controller.cleartext) {
            Text(stringResource(R.string.models_cleartext_plate), style = DsType.small13, color = colors.warnLabel)
        }
        return
    }

    val listed = (state.webProviders as? WebProvidersState.Ready)?.providers
    val providersFailed = state.webProviders is WebProvidersState.Failed

    // ---- Search capability ----
    val searchId = FieldId(SettingsNamespaces.WEB, WebSearchRules.SEARCH)
    val searchSelected = if (searchId in state.writing) {
        (state.writing[searchId] as? JsonPrimitive)?.contentOrNull.orEmpty()
    } else {
        WebSearchRules.selectedProvider(web, WebSearchRules.Capability.Search)
    }
    val searchAuto = WebSearchRules.supportsAuto(web, WebSearchRules.Capability.Search)
    val searchOptions = remember(listed, searchSelected, state.namespaces) {
        WebSearchRules.providerOptions(WebSearchRules.Capability.Search, listed, searchSelected, state.namespaces)
    }

    SectionHeader(stringResource(R.string.hs_web_search_section))
    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable)) {
        WebProviderPicker(
            capability = WebSearchRules.Capability.Search,
            selected = searchSelected,
            autoAvailable = searchAuto,
            options = searchOptions,
            languages = languages,
            providersFailed = providersFailed,
            writable = state.writable,
            overridden = overriddenKeys(web, listOf(WebSearchRules.SEARCH)).isNotEmpty(),
            busy = searchId in state.writing,
            failure = state.failures[searchId],
            onSelect = { id ->
                val ops = WebSearchRules.selectProviderOps(web, WebSearchRules.Capability.Search, id)
                val shown = if (id.isEmpty()) null else JsonPrimitive(id)
                controller.write(SettingsNamespaces.WEB, ops, mapOf(searchId to shown))
            },
            onReset = { controller.resetKeys(SettingsNamespaces.WEB, listOf(WebSearchRules.SEARCH)) },
            onRetryProviders = controller::loadWebProviders,
        )
        when {
            searchSelected == WebSearchRules.SEARCH_API && apiRow != null -> {
                HorizontalDivider(color = colors.borderL1)
                if (!billsByChoice) {
                    WebSearchKey(SettingsNamespaces.WEB_API, state, controller, hostLabel)
                    apiFields["baseURL"]?.let { field ->
                        SettingsFieldControl(field, knownFieldText(SettingsNamespaces.WEB_API, "baseURL") ?: fallbackFieldText(field), state, controller, hostLabel)
                    }
                }
                apiFields["count"]?.let { field ->
                    SettingsFieldControl(field, knownFieldText(SettingsNamespaces.WEB_API, "count") ?: fallbackFieldText(field), state, controller, hostLabel)
                }
                if (billsByChoice) {
                    WebBillingControl(WebSearchRules.Capability.Search, state, controller)
                }
            }
            searchSelected == WebSearchRules.MESSAGES_SEARCH && legacyRow != null -> {
                HorizontalDivider(color = colors.borderL1)
                WebSearchKey(SettingsNamespaces.WEB_SEARCH, state, controller, hostLabel)
                WebSearchRules.sectionFieldKeys(searchApi = false).forEach { key ->
                    legacyFields[key]?.let { field ->
                        SettingsFieldControl(field, knownFieldText(SettingsNamespaces.WEB_SEARCH, key) ?: fallbackFieldText(field), state, controller, hostLabel)
                    }
                }
            }
        }
    }

    // ---- Fetch capability ----
    val fetchId = FieldId(SettingsNamespaces.WEB, WebSearchRules.FETCH)
    val fetchSelected = if (fetchId in state.writing) {
        (state.writing[fetchId] as? JsonPrimitive)?.contentOrNull.orEmpty()
    } else {
        WebSearchRules.selectedProvider(web, WebSearchRules.Capability.Fetch)
    }
    val fetchAuto = WebSearchRules.supportsAuto(web, WebSearchRules.Capability.Fetch)
    val fetchOptions = remember(listed, fetchSelected, state.namespaces) {
        WebSearchRules.providerOptions(WebSearchRules.Capability.Fetch, listed, fetchSelected, state.namespaces)
    }

    SectionHeader(stringResource(R.string.hs_web_fetch_section))
    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable)) {
        WebProviderPicker(
            capability = WebSearchRules.Capability.Fetch,
            selected = fetchSelected,
            autoAvailable = fetchAuto,
            options = fetchOptions,
            languages = languages,
            providersFailed = providersFailed,
            writable = state.writable,
            overridden = overriddenKeys(web, listOf(WebSearchRules.FETCH)).isNotEmpty(),
            busy = fetchId in state.writing,
            failure = state.failures[fetchId],
            onSelect = { id ->
                val ops = WebSearchRules.selectProviderOps(web, WebSearchRules.Capability.Fetch, id)
                val shown = if (id.isEmpty()) null else JsonPrimitive(id)
                controller.write(SettingsNamespaces.WEB, ops, mapOf(fetchId to shown))
            },
            onReset = { controller.resetKeys(SettingsNamespaces.WEB, listOf(WebSearchRules.FETCH)) },
            onRetryProviders = controller::loadWebProviders,
        )
        if (fetchSelected == WebSearchRules.FETCH_API && apiRow != null && billsByChoice) {
            HorizontalDivider(color = colors.borderL1)
            WebBillingControl(WebSearchRules.Capability.Fetch, state, controller)
        }
    }

    if (controller.cleartext && (searchSelected == WebSearchRules.MESSAGES_SEARCH || (!billsByChoice && searchSelected == WebSearchRules.SEARCH_API))) {
        Text(stringResource(R.string.models_cleartext_plate), style = DsType.small13, color = colors.warnLabel)
    }
}

@Composable
private fun rememberActiveLanguageTags(): List<String> {
    val locales = LocalConfiguration.current.locales
    return remember(locales) {
        (0 until locales.size()).map { locales[it].toLanguageTag() }
    }
}

@Composable
private fun webProviderLabel(option: WebSearchRules.ProviderOption): String {
    val base = when (option.id) {
        WebSearchRules.SEARCH_API -> stringResource(R.string.hs_web_provider_deepseek)
        WebSearchRules.MESSAGES_SEARCH -> stringResource(R.string.hs_web_provider_legacy)
        WebSearchRules.HTTP_FETCH -> stringResource(R.string.hs_web_provider_local)
        WebSearchRules.FETCH_API -> stringResource(R.string.hs_web_provider_deepseek_fetch)
        else -> option.title ?: option.id
    }
    return if (option.missing) stringResource(R.string.hs_web_provider_missing, base) else base
}

@Composable
private fun WebProviderPicker(
    capability: WebSearchRules.Capability,
    selected: String,
    autoAvailable: Boolean,
    options: List<WebSearchRules.ProviderOption>,
    languages: List<String>,
    providersFailed: Boolean,
    writable: Boolean,
    overridden: Boolean,
    busy: Boolean,
    failure: com.labteto.dshmobile.core.settings.FieldFailure?,
    onSelect: (String) -> Unit,
    onReset: () -> Unit,
    onRetryProviders: () -> Unit,
) {
    val colors = DsTheme.colors
    val sectionLabel = stringResource(
        if (capability == WebSearchRules.Capability.Search) R.string.hs_web_search_section else R.string.hs_web_fetch_section,
    )
    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        if (autoAvailable) {
            val isAuto = selected.isEmpty()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = DsSpacing.touchTarget)
                    .selectable(selected = isAuto, enabled = writable && !busy, role = Role.RadioButton) {
                        if (!isAuto) onSelect("")
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = isAuto, onClick = null, enabled = writable && !busy, colors = radioColors())
                Spacer(Modifier.width(DsSpacing.medium))
                Text(stringResource(R.string.hs_web_provider_auto), style = DsType.std14, color = colors.labelPrimary, modifier = Modifier.weight(1f))
            }
        }
        options.forEach { option ->
            val isChosen = selected == option.id
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = DsSpacing.touchTarget)
                    .selectable(selected = isChosen, enabled = writable && !busy, role = Role.RadioButton) {
                        if (!isChosen) onSelect(option.id)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = isChosen, onClick = null, enabled = writable && !busy, colors = radioColors())
                Spacer(Modifier.width(DsSpacing.medium))
                Text(webProviderLabel(option), style = DsType.std14, color = colors.labelPrimary, modifier = Modifier.weight(1f))
            }
        }
        val selectedOption = options.firstOrNull { it.id == selected }
        val description = when {
            autoAvailable && selected.isEmpty() && capability == WebSearchRules.Capability.Search ->
                stringResource(R.string.hs_web_auto_hint)
            selectedOption != null -> WebSearchRules.resolveLocalizedText(selectedOption.description, languages)
            else -> null
        }
        description?.let { Text(it, style = DsType.small13, color = colors.labelTertiary) }
        val isOfficial = selected in setOf(
            WebSearchRules.SEARCH_API, WebSearchRules.MESSAGES_SEARCH, WebSearchRules.HTTP_FETCH, WebSearchRules.FETCH_API, "",
        )
        if (!isOfficial && selectedOption?.missing != true) {
            Text(stringResource(R.string.hs_web_plugin_hint), style = DsType.small13, color = colors.labelTertiary)
        }
        if (providersFailed) {
            Text(stringResource(R.string.hs_web_providers_failed), style = DsType.small13, color = colors.warnLabel)
            SettingsButton(stringResource(R.string.common_retry), onRetryProviders)
        }
        OverrideLine(sectionLabel, overridden, writable, busy, onReset)
        FailureLine(failure)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebBillingControl(
    capability: WebSearchRules.Capability,
    state: HarnessSettingsState,
    controller: HarnessSettingsController,
) {
    val colors = DsTheme.colors
    val api = state.namespaces[SettingsNamespaces.WEB_API] ?: return
    val fieldName = WebSearchRules.billingFieldFor(capability)
    val fieldId = FieldId(SettingsNamespaces.WEB_API, fieldName)
    val busy = fieldId in state.writing
    val current = if (busy) {
        (state.writing[fieldId] as? JsonPrimitive)?.contentOrNull ?: WebSearchRules.billingValue(api, capability)
    } else {
        WebSearchRules.billingValue(api, capability)
    }
    val overrides = remember(api, capability) { WebSearchRules.billingAdvancedOverrides(api, capability) }
    val locked = !state.writable || busy || overrides.isNotEmpty()
    val overridden = overriddenKeys(api, listOf(fieldName)).isNotEmpty()
    val billingLabel = stringResource(R.string.hs_web_billing)

    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny),
        ) {
            FieldHeader(billingLabel, overridden)
            if (overrides.isNotEmpty()) {
                DsPill(
                    stringResource(R.string.hs_web_billing_override, technicalDisplay(overrides.joinToString(", "))),
                    warn = true,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        }
        WebSearchRules.BILLING_MODES.forEach { mode ->
            val selected = current == mode
            val labelRes = when (mode) {
                "account" -> R.string.hs_web_billing_account
                "api-key" -> R.string.hs_web_billing_api_key
                else -> R.string.hs_web_billing_auto
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = DsSpacing.touchTarget)
                    .selectable(selected = selected, enabled = !locked, role = Role.RadioButton) {
                        if (!selected) {
                            val ops = WebSearchRules.selectBillingOps(api, capability, mode)
                            if (ops.isNotEmpty()) controller.write(SettingsNamespaces.WEB_API, ops, mapOf(fieldId to JsonPrimitive(mode)))
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected, onClick = null, enabled = !locked, colors = radioColors())
                Spacer(Modifier.width(DsSpacing.medium))
                Text(stringResource(labelRes), style = DsType.std14, color = colors.labelPrimary, modifier = Modifier.weight(1f))
            }
        }
        val hintRes = when (current) {
            "account" -> R.string.hs_web_billing_account_hint
            "api-key" -> R.string.hs_web_billing_api_key_hint
            else -> R.string.hs_web_billing_auto_hint
        }
        Text(stringResource(hintRes), style = DsType.small13, color = colors.labelTertiary)
        FailureLine(state.failures[fieldId])
        if (overridden && state.writable && overrides.isEmpty()) {
            SettingsButton(
                text = stringResource(R.string.hs_reset),
                onClick = { controller.resetKeys(SettingsNamespaces.WEB_API, listOf(fieldName)) },
                enabled = !busy,
                variant = com.labteto.dshmobile.ui.components.DsButtonVariant.Ghost,
                description = stringResource(R.string.hs_reset_for, billingLabel),
            )
        }
    }
}

/** The key, stored through the credentials domain under the reference the selected API's section names. */
@Composable
private fun WebSearchKey(sectionNs: String, state: HarnessSettingsState, controller: HarnessSettingsController, hostLabel: String) {
    val section = state.namespaces[sectionNs]
    val ref = WebSearchRules.keyRef(section)
    val info = state.credentials[ref]
    val stored = info?.configured == true
    // As on the Models screen: a key the harness cannot write (its environment's) is explained, not edited.
    val writable = info?.writable != false
    // The default key is the one the DeepSeek model provider uses too; say so before it is replaced or removed.
    val others = remember(ref, state.namespaces) { WebSearchRules.otherUsersOf(ref, state.namespaces.values) }
    val sharedNote = if (others.isEmpty()) null
    else stringResource(R.string.hs_key_shared, technicalDisplay(others.joinToString(", ")))
    SecretControl(
        label = stringResource(R.string.models_key_label),
        status = when {
            info == null -> ""
            stored -> stringResource(R.string.models_key_saved_line)
            else -> stringResource(R.string.hs_key_unset)
        },
        hint = stringResource(R.string.hs_key_hint),
        writable = writable,
        notWritableText = stringResource(R.string.models_key_from_env),
        canRemove = stored && writable,
        busy = ref in state.credentialWork,
        failure = state.credentialFailures[ref],
        cleartext = controller.cleartext,
        hostLabel = hostLabel,
        removeTitle = stringResource(R.string.hs_key_remove_title),
        removeBody = stringResource(R.string.hs_key_remove_body),
        onSave = { controller.saveKey(ref, it) },
        onRemove = { controller.removeKey(ref) },
        onDismissFailure = { controller.dismissCredentialFailure(ref) },
        sharedNote = sharedNote,
    )
}

// -------------------------------------------------------------------------------------- subagents

@Composable
private fun SubagentsBody(state: HarnessSettingsState, controller: HarnessSettingsController, hostLabel: String) {
    if (SettingsNamespaces.SUBAGENT in state.namespaces) {
        SectionHeader(stringResource(R.string.hs_sec_limits))
        KnownSection(SettingsNamespaces.SUBAGENT, listOf("maxDepth", "maxActiveSubagents"), state, controller, hostLabel)
    }
    if (SettingsNamespaces.SUBAGENT_MODELS in state.namespaces) {
        SectionHeader(stringResource(R.string.hs_sec_models))
        DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.medium)) {
            if (hasSubagentDefaultModel(state.namespaces[SettingsNamespaces.SUBAGENT_MODELS])) {
                SubagentDefaultModelControl(state, controller)
                HorizontalDivider(color = DsTheme.colors.borderL1)
            }
            ModelAllowlist(state, controller)
        }
    }
}

/**
 * The default route for subagents started without an explicit model (`defaultModel`), or unset to
 * inherit the parent agent's model. Present on harness 0.3+.
 */
@Composable
private fun SubagentDefaultModelControl(state: HarnessSettingsState, controller: HarnessSettingsController) {
    val colors = DsTheme.colors
    val ns = SettingsNamespaces.SUBAGENT_MODELS
    val view = state.namespaces[ns]
    val defaultId = FieldId(ns, "defaultModel")
    val busy = defaultId in state.writing
    val stored = defaultSubagentRoute(view)
    val current = if (busy) parseRoute(state.writing[defaultId]) else stored
    val overridden = overriddenKeys(view, listOf("defaultModel")).isNotEmpty()
    val label = stringResource(R.string.hs_subagent_default_model)
    var expanded by remember { mutableStateOf(false) }

    val catalog = state.catalog
    val candidates = remember(catalog, current) {
        (catalog as? CatalogState.Ready)?.let { defaultModelCandidates(it.catalog.groups, current) }.orEmpty()
    }
    val activeCandidate = candidates.firstOrNull { it.route == current }
    val currentSummary = when {
        current == null -> stringResource(R.string.hs_subagent_default_inherit)
        activeCandidate != null -> "${activeCandidate.providerName} / ${activeCandidate.modelName}"
        else -> "${current.provider} / ${current.model}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        FieldHeader(label, overridden)
        Text(stringResource(R.string.hs_subagent_default_model_hint), style = DsType.small13, color = colors.labelTertiary)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
        ) {
            Text(
                technicalDisplay(currentSummary),
                style = DsType.std14,
                color = colors.labelPrimary,
                modifier = Modifier.weight(1f),
            )
            if (activeCandidate != null && !activeCandidate.available) {
                DsPill(stringResource(R.string.hs_models_retired), warn = true)
            }
        }
        if (state.writable) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                SettingsButton(
                    text = stringResource(if (expanded) R.string.common_done else R.string.models_choose),
                    onClick = { expanded = !expanded },
                    enabled = !busy,
                )
                if (overridden) {
                    SettingsButton(
                        text = stringResource(R.string.hs_reset),
                        onClick = {
                            expanded = false
                            controller.resetKeys(ns, listOf("defaultModel"))
                        },
                        enabled = !busy,
                        variant = com.labteto.dshmobile.ui.components.DsButtonVariant.Ghost,
                        description = stringResource(R.string.hs_reset_for, label),
                    )
                }
            }
        }
        FailureLine(state.failures[defaultId])
        if (!expanded) return

        // Inherit parent model option
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = DsSpacing.touchTarget)
                .selectable(selected = current == null, enabled = state.writable && !busy, role = Role.RadioButton) {
                    if (current != null) {
                        controller.write(ns, subagentDefaultOps(null), mapOf(defaultId to null))
                    }
                    expanded = false
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = current == null, onClick = null, enabled = state.writable && !busy, colors = radioColors())
            Spacer(Modifier.width(DsSpacing.medium))
            Text(stringResource(R.string.hs_subagent_default_inherit), style = DsType.std14, color = colors.labelPrimary, modifier = Modifier.weight(1f))
        }
        when (catalog) {
            CatalogState.Idle, CatalogState.Loading -> FeatureProgress()
            is CatalogState.Failed -> {
                Text(stringResource(R.string.hs_models_load_failed), style = DsType.small13, color = colors.error)
                SettingsButton(stringResource(R.string.common_retry), controller::loadCatalog)
            }
            is CatalogState.Ready -> {
                candidates.groupBy { it.providerName }.forEach { (provider, models) ->
                    Text(
                        technicalDisplay(provider),
                        style = DsType.small13Strong,
                        color = colors.labelTertiary,
                        modifier = Modifier.padding(top = DsSpacing.small).semantics { heading() },
                    )
                    models.forEach { candidate ->
                        val isChosen = current == candidate.route
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = DsSpacing.touchTarget)
                                .selectable(selected = isChosen, enabled = state.writable && !busy, role = Role.RadioButton) {
                                    if (!isChosen) {
                                        controller.write(
                                            ns,
                                            subagentDefaultOps(candidate.route),
                                            mapOf(defaultId to routeJson(candidate.route)),
                                        )
                                    }
                                    expanded = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = isChosen, onClick = null, enabled = state.writable && !busy, colors = radioColors())
                            Spacer(Modifier.width(DsSpacing.medium))
                            Text(technicalDisplay(candidate.modelName), style = DsType.std14, color = colors.labelPrimary, modifier = Modifier.weight(1f))
                            if (!candidate.available) DsPill(stringResource(R.string.hs_models_retired), warn = true)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The switch that lets an agent choose a model for each subagent, and the models it may choose from.
 * Changes are saved as they are made. The harness refuses an enabled list with nothing in it, so the
 * first model chosen after the switch is turned on writes both, and the last cannot be taken off.
 */
@Composable
private fun ModelAllowlist(state: HarnessSettingsState, controller: HarnessSettingsController) {
    val colors = DsTheme.colors
    val ns = SettingsNamespaces.SUBAGENT_MODELS
    val view = state.namespaces[ns]
    val enabledId = FieldId(ns, "enabled")
    val allowedId = FieldId(ns, "allowedModels")
    val stored = allowedRoutes(view)
    val routes = if (allowedId in state.writing) parseRoutes(state.writing[allowedId]) else stored
    val enabled = if (enabledId in state.writing) {
        (state.writing[enabledId] as? JsonPrimitive)?.booleanOrNull == true
    } else {
        modelSelectionEnabled(view)
    }
    // The switch was turned on with nothing chosen yet: nothing is written until a model is picked.
    var armed by rememberSaveable { mutableStateOf(false) }
    var keepOne by remember { mutableStateOf(false) }

    // The list follows the keys the harness holds, so it is read each time this page opens, and again
    // when the Models page (where a key is added) closes over it. Never once per screen.
    val monitor = hiltViewModel<ModelSetupViewModel>().monitor
    val modelsRequest by monitor.request.collectAsStateWithLifecycle()
    var modelsOpened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { controller.loadCatalog() }
    LaunchedEffect(modelsRequest) {
        if (modelsRequest != null) modelsOpened = true
        else if (modelsOpened) {
            modelsOpened = false
            controller.loadCatalog()
        }
    }

    // With nothing to choose from the switch cannot stay on (the harness refuses an enabled list
    // with no model in it), so it says why instead of arming itself.
    val blocked = modelSwitchBlocked(state.catalog, routes, enabled)
    val listShown = (enabled || armed) && !blocked
    LaunchedEffect(blocked) { if (blocked) armed = false }

    ToggleRow(
        label = stringResource(R.string.hs_f_model_choice),
        checked = listShown,
        hint = stringResource(R.string.hs_f_model_choice_hint),
        enabled = state.writable && !blocked,
    ) {
        keepOne = false
        if (!listShown) {
            if (routes.isEmpty()) {
                armed = true
            } else {
                controller.write(ns, modelSelectionSwitchOps(true), mapOf(enabledId to JsonPrimitive(true)))
            }
        } else {
            armed = false
            if (enabled) controller.write(ns, modelSelectionSwitchOps(false), mapOf(enabledId to JsonPrimitive(false)))
        }
    }
    // The switch and the list are two fields; one reset clears whichever of them carries an override.
    val modelKeys = listOf(enabledId.key, allowedId.key)
    OverrideLine(
        label = stringResource(R.string.hs_f_model_choice),
        overridden = overriddenKeys(view, modelKeys).isNotEmpty(),
        writable = state.writable,
        busy = enabledId in state.writing || allowedId in state.writing,
        onReset = {
            armed = false
            controller.resetKeys(ns, modelKeys)
        },
    )
    FailureLine(state.failures[enabledId] ?: state.failures[allowedId])
    if (blocked) {
        NoModelsNote { monitor.open(ModelsRequest.Connected) }
        return
    }
    if (!listShown) return

    Text(
        stringResource(R.string.hs_models_list_label),
        style = DsType.std14Strong,
        color = colors.labelPrimary,
        modifier = Modifier.semantics { heading() },
    )
    if (armed && routes.isEmpty() && state.catalog is CatalogState.Ready) {
        Text(stringResource(R.string.hs_models_pick_one), style = DsType.small13, color = colors.warnLabel)
    }
    if (keepOne) {
        Text(
            stringResource(R.string.hs_models_keep_one),
            style = DsType.small13,
            color = colors.warnLabel,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    when (val list = modelListView(state.catalog, routes)) {
        ModelListView.Loading -> FeatureProgress()
        ModelListView.Failed -> {
            Text(stringResource(R.string.hs_models_load_failed), style = DsType.small13, color = colors.error)
            SettingsButton(stringResource(R.string.common_retry), controller::loadCatalog)
        }
        is ModelListView.NoModels -> {
            // The harness answered and lists nothing: say why and where to fix it. Stored routes it no
            // longer advertises stay below, so they can still be taken off.
            NoModelsNote { monitor.open(ModelsRequest.Connected) }
            ModelGroups(list.retired, enabled, armed, routes, state, controller, ns) { keepOne = it; if (!it) armed = false }
        }
        is ModelListView.Models ->
            ModelGroups(list.candidates, enabled, armed, routes, state, controller, ns) { keepOne = it; if (!it) armed = false }
    }
}

/** Why the model list is empty, and the way to the page where that is fixed. */
@Composable
private fun NoModelsNote(onOpenModels: () -> Unit) {
    Text(
        stringResource(R.string.hs_models_none_why),
        style = DsType.small13,
        color = DsTheme.colors.labelSecondary,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    SettingsButton(stringResource(R.string.models_open), onOpenModels)
}

/** The models, grouped under their provider, each a checkbox. [onKeepOne] reports whether the last-model rule refused a tap. */
@Composable
private fun ModelGroups(
    candidates: List<ModelCandidate>,
    enabled: Boolean,
    armed: Boolean,
    routes: List<AllowedRoute>,
    state: HarnessSettingsState,
    controller: HarnessSettingsController,
    ns: String,
    onKeepOne: (Boolean) -> Unit,
) {
    val colors = DsTheme.colors
    candidates.groupBy { it.providerName }.forEach { (provider, models) ->
        Text(
            technicalDisplay(provider),
            style = DsType.small13Strong,
            color = colors.labelTertiary,
            modifier = Modifier.padding(top = DsSpacing.small).semantics { heading() },
        )
        models.forEach { candidate ->
            ModelRow(candidate.modelName, candidate.selected, !candidate.available, state.writable) {
                when (val toggle = routeToggle(routes, enabled, armed, candidate.route)) {
                    RouteToggle.KeepOne -> onKeepOne(true)
                    is RouteToggle.Write -> {
                        onKeepOne(false)
                        controller.write(ns, toggle.ops, toggle.shown.mapKeys { FieldId(ns, it.key) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelRow(name: String, selected: Boolean, retired: Boolean, writable: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = DsSpacing.touchTarget)
            .toggleable(value = selected, enabled = writable, role = Role.Checkbox) { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = selected, onCheckedChange = null, enabled = writable, colors = checkboxColors())
        Spacer(Modifier.width(DsSpacing.medium))
        Text(technicalDisplay(name), style = DsType.std14, color = DsTheme.colors.labelPrimary, modifier = Modifier.weight(1f))
        if (retired) DsPill(stringResource(R.string.hs_models_retired), warn = true)
    }
}

// ------------------------------------------------------------------------------- default permissions

@Composable
private fun PermissionsBody(state: HarnessSettingsState, controller: HarnessSettingsController) {
    val ns = permissionNamespace(state.namespaces.keys) ?: return
    val view = state.namespaces[ns]
    val fieldId = FieldId(ns, "defaultPreset")
    val busy = fieldId in state.writing
    var confirmFullAccess by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { controller.loadPermissionCatalog() }

    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
        when (val catalogState = state.permissionCatalog) {
            PermissionCatalogState.Idle, PermissionCatalogState.Loading -> FeatureProgress()
            is PermissionCatalogState.Failed -> {
                Text(stringResource(R.string.hs_permissions_load_failed), style = DsType.small13, color = DsTheme.colors.error)
                SettingsButton(stringResource(R.string.common_retry), controller::loadPermissionCatalog)
            }
            is PermissionCatalogState.Ready -> {
                val options = remember(catalogState.catalog) { defaultPermissionOptions(catalogState.catalog) }
                val current = if (busy) {
                    (state.writing[fieldId] as? JsonPrimitive)?.contentOrNull
                } else {
                    currentDefaultPermission(view, catalogState.catalog)
                }
                fun commit(preset: String) {
                    controller.write(
                        ns,
                        listOf(SettingsPathOpView.Set(listOf("defaultPreset"), JsonPrimitive(preset))),
                        mapOf(fieldId to JsonPrimitive(preset)),
                    )
                }
                options.forEach { option ->
                    PermissionCard(
                        option = option,
                        selected = option.value == current,
                        onSelect = {
                            if (!state.writable || busy || option.value == current) return@PermissionCard
                            if (option.value == FULL_ACCESS_PRESET) confirmFullAccess = true
                            else commit(option.value)
                        },
                    )
                }
                OverrideLine(
                    label = stringResource(R.string.hs_page_permissions),
                    overridden = overriddenKeys(view, listOf("defaultPreset")).isNotEmpty(),
                    writable = state.writable,
                    busy = busy,
                    onReset = { controller.resetKeys(ns, listOf("defaultPreset")) },
                )
                FailureLine(state.failures[fieldId])
                if (confirmFullAccess) {
                    FullAccessConfirmDialog(
                        onDismiss = { confirmFullAccess = false },
                        onConfirm = {
                            confirmFullAccess = false
                            commit(FULL_ACCESS_PRESET)
                        },
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------- default agent presets

@Composable
private fun AgentPresetsBody(state: HarnessSettingsState, controller: HarnessSettingsController) {
    val colors = DsTheme.colors
    val ns = SettingsNamespaces.AGENT_PRESET_REGISTRY
    val view = state.namespaces[ns]
    val fieldId = FieldId(ns, "selectedDefault")
    val busy = fieldId in state.writing

    LaunchedEffect(Unit) { controller.loadAgentPresets() }

    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        when (val rosterState = state.agentPresets) {
            AgentPresetsState.Idle, AgentPresetsState.Loading -> FeatureProgress()
            is AgentPresetsState.Failed -> {
                Text(stringResource(R.string.hs_presets_load_failed), style = DsType.small13, color = colors.error)
                SettingsButton(stringResource(R.string.common_retry), controller::loadAgentPresets)
            }
            is AgentPresetsState.Ready -> {
                val entries = rosterState.roster.presets
                if (entries.isEmpty()) {
                    Text(stringResource(R.string.presets_empty), style = DsType.small13, color = colors.labelTertiary)
                    return@DsCard
                }
                val current = if (busy) {
                    (state.writing[fieldId] as? JsonPrimitive)?.contentOrNull
                } else {
                    currentDefaultAgentPreset(view, rosterState.roster)
                }
                entries.forEach { entry ->
                    val selected = entry.id == current
                    val selectable = state.writable && !busy && entry.broken == null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = DsSpacing.touchTarget)
                            .selectable(selected = selected, enabled = selectable, role = Role.RadioButton) {
                                if (!selected) {
                                    controller.write(
                                        ns,
                                        listOf(SettingsPathOpView.Set(listOf("selectedDefault"), JsonPrimitive(entry.id))),
                                        mapOf(fieldId to JsonPrimitive(entry.id)),
                                    )
                                }
                            }
                            .padding(vertical = DsSpacing.tiny),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null, enabled = selectable, colors = radioColors())
                        Spacer(Modifier.width(DsSpacing.medium))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                            Text(
                                entry.displayName(),
                                style = DsType.std14,
                                color = if (entry.broken == null) colors.labelPrimary else colors.labelTertiary,
                            )
                            entry.displayDescription()?.let {
                                Text(it, style = DsType.small13, color = colors.labelTertiary)
                            }
                            entry.broken?.let {
                                Text(stringResource(R.string.presets_broken, it), style = DsType.caption11, color = colors.warnLabel)
                            }
                        }
                    }
                }
                OverrideLine(
                    label = stringResource(R.string.hs_page_agent_presets),
                    overridden = overriddenKeys(view, listOf("selectedDefault")).isNotEmpty(),
                    writable = state.writable,
                    busy = busy,
                    onReset = { controller.resetKeys(ns, listOf("selectedDefault")) },
                )
                FailureLine(state.failures[fieldId])
            }
        }
    }
}
