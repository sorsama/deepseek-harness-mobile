package com.labteto.dshmobile.core.settings

import com.labteto.dshmobile.core.wire.dto.AgentPresetListValue
import com.labteto.dshmobile.core.wire.dto.CUSTOM_PRESET
import com.labteto.dshmobile.core.wire.dto.ModelProviderGroup
import com.labteto.dshmobile.core.wire.dto.PermissionCatalog
import com.labteto.dshmobile.core.wire.dto.PresetOption
import com.labteto.dshmobile.core.wire.dto.SettingsDescribeValue
import com.labteto.dshmobile.core.wire.dto.SettingsNamespaceView
import com.labteto.dshmobile.core.wire.dto.SettingsPathOpView
import com.labteto.dshmobile.core.wire.dto.WebProviderList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The settings namespaces the app has pages for. The ids are the harness's profile entry ids
 * (`packages/client/ui-settings-*` spells them the same way: a client package may not import them).
 */
object SettingsNamespaces {
    const val WEB = "web"
    const val WEB_SEARCH = "web-search-deepseek"
    const val WEB_API = "web-deepseek-api"
    const val BASH = "bash-sandbox"
    const val PWSH = "pwsh-sandbox"
    const val SUBAGENT = "subagent"
    const val SUBAGENT_MODELS = "subagent-model-selection-settings"
    const val AGENT_LOOP = "agent-loop"
    const val SESSION_LOG = "session-log-deepseek"
    const val PERMISSION = "permission"
    const val MOBILE_PERMISSION = "mobile-permission"
    const val AGENT_PRESET_REGISTRY = "agent-preset-registry"

    /** The credential reference the search providers resolve when their section names none. */
    const val DEFAULT_KEY_REF = "DEEPSEEK_API_KEY"

    /** Every namespace a known page claims; the generic pages are for the rest. */
    val CLAIMED = setOf(
        WEB, WEB_SEARCH, WEB_API, BASH, PWSH, SUBAGENT, SUBAGENT_MODELS, AGENT_LOOP, SESSION_LOG,
        PERMISSION, MOBILE_PERMISSION, AGENT_PRESET_REGISTRY,
    )
}

/** One page of the Harness settings area. */
sealed interface SettingsPage {
    /** Stable across launches and locales; a key for lists and saved state. */
    val key: String

    data object WebSearch : SettingsPage { override val key = "web-search" }

    data object Shell : SettingsPage { override val key = "shell" }

    data object Subagents : SettingsPage { override val key = "subagents" }

    data object AgentLoop : SettingsPage { override val key = "agent-loop" }

    data object SessionLog : SettingsPage { override val key = "session-log" }

    data object Permissions : SettingsPage { override val key = "permissions" }

    data object AgentPresets : SettingsPage { override val key = "agent-presets" }

    /**
     * DeepSeek sign-in. Not a settings namespace: its state is the harness's account calls, so it is
     * never produced by [settingsPages]; the screen adds it when the harness has those calls.
     */
    data object Account : SettingsPage { override val key = "account" }

    /** A namespace the app has no page for: its fields come from what the harness describes. */
    data class Generic(val ns: String) : SettingsPage { override val key get() = "ns:$ns" }
}

/**
 * The pages this harness offers, in the order the area lists them: the known pages first, then
 * the namespaces it does not know, which the harness allows a client to generate a page for.
 *
 * A known page is offered when the namespace the web client mounts it on is described, so a harness
 * built without a plugin shows no trace of it. A generic page also needs a field to show.
 */
fun settingsPages(described: SettingsDescribeValue): List<SettingsPage> {
    val served = described.namespaces.associateBy { it.ns }
    val known = buildList {
        if (SettingsNamespaces.WEB in served || SettingsNamespaces.WEB_SEARCH in served) add(SettingsPage.WebSearch)
        if (shellNamespace(served.keys) != null) add(SettingsPage.Shell)
        if (SettingsNamespaces.SUBAGENT in served || SettingsNamespaces.SUBAGENT_MODELS in served) add(SettingsPage.Subagents)
        if (SettingsNamespaces.AGENT_LOOP in served) add(SettingsPage.AgentLoop)
        if (SettingsNamespaces.SESSION_LOG in served) add(SettingsPage.SessionLog)
        if (permissionNamespace(served.keys) != null) add(SettingsPage.Permissions)
        if (SettingsNamespaces.AGENT_PRESET_REGISTRY in served) add(SettingsPage.AgentPresets)
    }
    val generic = described.namespaces
        .filter { it.ns !in SettingsNamespaces.CLAIMED && it.autoGenerate && settingsFields(it).isNotEmpty() }
        .sortedBy { it.ns }
        .map { SettingsPage.Generic(it.ns) }
    return known + generic
}

/** The namespaces a page reads and writes, among those the harness serves. */
fun pageNamespaces(page: SettingsPage, served: Collection<String>): List<String> {
    val wanted = when (page) {
        SettingsPage.WebSearch -> listOf(SettingsNamespaces.WEB, SettingsNamespaces.WEB_SEARCH, SettingsNamespaces.WEB_API)
        SettingsPage.Shell -> listOfNotNull(shellNamespace(served))
        SettingsPage.Subagents -> listOf(SettingsNamespaces.SUBAGENT, SettingsNamespaces.SUBAGENT_MODELS)
        SettingsPage.AgentLoop -> listOf(SettingsNamespaces.AGENT_LOOP)
        SettingsPage.SessionLog -> listOf(SettingsNamespaces.SESSION_LOG)
        SettingsPage.Permissions -> listOfNotNull(permissionNamespace(served))
        SettingsPage.AgentPresets -> listOf(SettingsNamespaces.AGENT_PRESET_REGISTRY)
        SettingsPage.Account -> emptyList()
        is SettingsPage.Generic -> listOf(page.ns)
    }
    return wanted.filter { it in served }
}

/**
 * The permission-preset namespace to edit: the built-in Android runtime composes `mobile-permission`
 * in place of upstream's `permission`.
 */
fun permissionNamespace(served: Collection<String>): String? = when {
    SettingsNamespaces.MOBILE_PERMISSION in served -> SettingsNamespaces.MOBILE_PERMISSION
    SettingsNamespaces.PERMISSION in served -> SettingsNamespaces.PERMISSION
    else -> null
}

/**
 * The shell executor namespace to edit: the base bundle composes exactly one per platform, the
 * PowerShell one on Windows and the bash one elsewhere (the phone's own harness is bash).
 */
fun shellNamespace(served: Collection<String>): String? = when {
    SettingsNamespaces.PWSH in served -> SettingsNamespaces.PWSH
    SettingsNamespaces.BASH in served -> SettingsNamespaces.BASH
    else -> null
}

/** Whether any namespace in [views] only applies after a harness restart. */
fun needsRestart(views: Collection<SettingsNamespaceView>): Boolean = views.any { it.applies == "restart" }

// ---------------------------------------------------------------------------- overrides

/**
 * The keys among [keys] whose value the user layer carries: an override. Presence, not inequality:
 * a switch flipped off and on again leaves `enabled: true` in the user layer, equal to the
 * deployment's value but still an override, and the person can only see and clear it if it counts.
 */
fun overriddenKeys(view: SettingsNamespaceView?, keys: Collection<String>): List<String> {
    val user = view?.user as? JsonObject ?: return emptyList()
    return keys.filter { user.containsKey(it) }
}

/** The writes that give every override among [keys] back to the deployment's value (`unset`, never a `set`). */
fun resetOps(view: SettingsNamespaceView?, keys: Collection<String>): List<SettingsPathOpView> =
    overriddenKeys(view, keys).map { SettingsPathOpView.Unset(listOf(it)) }

// ---------------------------------------------------------------------------- web search

/**
 * How the web-search page's three namespaces and one credential fit together
 * (`packages/client/ui-settings-web-search`).
 *
 * `web` picks the search and the fetch provider; the switch writes both at once, to the Search and
 * Fetch APIs or to Messages search with plain HTTP fetch. `web-search-deepseek` holds the Messages
 * settings and `web-deepseek-api` the Search API's; the page edits the endpoint and the limit of
 * whichever is selected. The key is neither: it goes through the credentials domain, under the
 * reference the selected section names.
 *
 * Harness 0.2.2-rc.2 changed the Search API's section. It no longer has an endpoint or a key of its
 * own to edit here (`baseURL`, `apiKeyEnv` and the inline `apiKey` are gone): `searchBilling` and
 * `fetchBilling` choose which DeepSeek credential each call is sent with, the signed-in account or
 * the DeepSeek API key the Models screen already manages. So on such a harness the page offers
 * those two choices and no key. Its `web.searchProvider` may also be unset, which there means the
 * harness picks by the model in use; the switch reads that as off and still writes both providers
 * outright when it is used. Which shape a harness has is read from the section's own schema.
 */
object WebSearchRules {
    const val SEARCH_API = "deepseek-search-api"
    const val FETCH_API = "deepseek-fetch-api"
    const val MESSAGES_SEARCH = "deepseek-official"
    const val HTTP_FETCH = "http"

    const val SEARCH = "searchProvider"
    const val FETCH = "fetchProvider"
    const val SEARCH_BILLING = "searchBilling"
    const val FETCH_BILLING = "fetchBilling"
    val BILLING_MODES = listOf("auto", "account", "api-key")

    enum class Capability { Search, Fetch }

    data class ProviderOption(
        val id: String,
        val title: String? = null,
        val description: JsonElement? = null,
        val missing: Boolean = false,
    )

    fun fieldFor(capability: Capability): String = when (capability) {
        Capability.Search -> SEARCH
        Capability.Fetch -> FETCH
    }

    fun billingFieldFor(capability: Capability): String = when (capability) {
        Capability.Search -> SEARCH_BILLING
        Capability.Fetch -> FETCH_BILLING
    }

    /** Whether the deployment composes no provider for [capability], so Automatic selection is offered. */
    fun supportsAuto(web: SettingsNamespaceView?, capability: Capability): Boolean =
        web != null && stringIn(web.base, fieldFor(capability)).isNullOrEmpty()

    /** The provider id currently selected for [capability], or empty when automatic/unset. */
    fun selectedProvider(web: SettingsNamespaceView?, capability: Capability): String =
        stringIn(web?.value, fieldFor(capability)).orEmpty()

    /**
     * Ordered provider choices for [capability]: official providers first, then plugin providers in
     * registration order, plus a selected id the host no longer registers. When [listed] is absent
     * (older hosts without `web/listProviders`), falls back to the served official sections.
     */
    fun providerOptions(
        capability: Capability,
        listed: WebProviderList?,
        selected: String,
        served: Map<String, SettingsNamespaceView>,
    ): List<ProviderOption> {
        val official = when (capability) {
            Capability.Search -> listOf(SEARCH_API, MESSAGES_SEARCH)
            Capability.Fetch -> listOf(HTTP_FETCH, FETCH_API)
        }
        val registered = when (capability) {
            Capability.Search -> listed?.search
            Capability.Fetch -> listed?.fetch
        }
        if (registered == null) {
            val ids = buildList {
                when (capability) {
                    Capability.Search -> {
                        if (SettingsNamespaces.WEB_API in served) add(SEARCH_API)
                        if (SettingsNamespaces.WEB_SEARCH in served) add(MESSAGES_SEARCH)
                    }
                    Capability.Fetch -> {
                        add(HTTP_FETCH)
                        if (SettingsNamespaces.WEB_API in served) add(FETCH_API)
                    }
                }
                if (selected.isNotEmpty() && selected !in this) add(selected)
            }
            return ids.map { ProviderOption(id = it) }
        }
        val ordered = official.flatMap { id -> registered.filter { it.id == id } } +
            registered.filter { it.id !in official }
        val options = ordered.map { ProviderOption(it.id, it.title, it.description, missing = false) }.toMutableList()
        if (selected.isNotEmpty() && options.none { it.id == selected }) {
            options += ProviderOption(id = selected, missing = true)
        }
        return options
    }

    /** Writes for choosing [targetId] (or empty for Automatic) for one capability. */
    fun selectProviderOps(web: SettingsNamespaceView, capability: Capability, targetId: String): List<SettingsPathOpView> {
        val field = fieldFor(capability)
        val user = web.user as? JsonObject
        val overridden = user?.containsKey(field) == true
        val composed = stringIn(web.base, field).orEmpty()
        return when {
            targetId.isEmpty() || composed == targetId ->
                if (overridden) listOf(SettingsPathOpView.Unset(listOf(field))) else emptyList()
            stringIn(web.value, field) == targetId && overridden -> emptyList()
            else -> listOf(SettingsPathOpView.Set(listOf(field), JsonPrimitive(targetId)))
        }
    }

    /** Current billing value for [capability] in `web-deepseek-api`, defaulting to `auto`. */
    fun billingValue(api: SettingsNamespaceView?, capability: Capability): String =
        stringIn(api?.value, billingFieldFor(capability))?.takeIf { it in BILLING_MODES } ?: "auto"

    /** YAML-only endpoint fields that override [capability] billing when non-empty. */
    fun billingAdvancedOverrides(api: SettingsNamespaceView?, capability: Capability): List<String> {
        val keys = when (capability) {
            Capability.Search -> listOf("searchBaseURL", "searchApiKeyEnv")
            Capability.Fetch -> listOf("fetchBaseURL", "fetchApiKeyEnv")
        }
        return keys.filter { !stringIn(api?.value, it).isNullOrBlank() }
    }

    /** Writes for choosing [billing] for [capability]; matching the deployment default clears the override. */
    fun selectBillingOps(api: SettingsNamespaceView, capability: Capability, billing: String): List<SettingsPathOpView> {
        val field = billingFieldFor(capability)
        val user = api.user as? JsonObject
        val overridden = user?.containsKey(field) == true
        val composed = stringIn(api.base, field)?.takeIf { it in BILLING_MODES } ?: "auto"
        return when {
            composed == billing -> if (overridden) listOf(SettingsPathOpView.Unset(listOf(field))) else emptyList()
            stringIn(api.value, field) == billing && overridden -> emptyList()
            else -> listOf(SettingsPathOpView.Set(listOf(field), JsonPrimitive(billing)))
        }
    }

    /** Resolve a plain string or locale map (`{"en": "...", "zh": "..."}`) for the active language tags. */
    fun resolveLocalizedText(element: JsonElement?, languageTags: List<String>): String? = when (element) {
        is JsonPrimitive -> element.contentOrNull?.takeIf { it.isNotBlank() }
        is JsonObject -> {
            val candidates = buildList {
                languageTags.forEach { tag ->
                    val lower = tag.lowercase()
                    add(lower)
                    val primary = lower.substringBefore('-').substringBefore('_')
                    if (primary != lower) add(primary)
                }
                add("en")
                add("")
            }.distinct()
            candidates.firstNotNullOfOrNull { key -> (element[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } }
                ?: element.values.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf { s -> s.isNotBlank() } }
        }
        else -> null
    }

    /** The switch exists only while the harness serves the selection and the Search API's section. */
    fun switchAvailable(served: Map<String, SettingsNamespaceView>): Boolean =
        SettingsNamespaces.WEB in served && SettingsNamespaces.WEB_API in served

    /** Whether the search provider in force is the Search API. */
    fun usesSearchApi(web: SettingsNamespaceView?): Boolean =
        web != null && stringIn(web.value, SEARCH) == SEARCH_API

    /** The namespace holding the selected API's endpoint. */
    fun sectionNamespace(searchApi: Boolean): String =
        if (searchApi) SettingsNamespaces.WEB_API else SettingsNamespaces.WEB_SEARCH

    /**
     * The section's fields this page offers, in the order it draws them. A field the harness's
     * schema does not have is simply not drawn, which is how both shapes of the Search API's
     * section share one list.
     */
    fun sectionFieldKeys(searchApi: Boolean): List<String> =
        if (searchApi) listOf("baseURL", "count", SEARCH_BILLING, FETCH_BILLING) else listOf("baseURL", "maxUses")

    /**
     * Whether the Search API's section, given its field names, chooses its credential by billing
     * (harness 0.2.2-rc.2) instead of naming a key. The page then has no key of its own to store.
     */
    fun billsByChoice(sectionFields: Set<String>): Boolean = SEARCH_BILLING in sectionFields

    /** The credential reference the section names, or the providers' default. */
    fun keyRef(section: SettingsNamespaceView?): String =
        section?.let { stringIn(it.value, "apiKeyEnv") }?.takeIf { it.isNotBlank() } ?: SettingsNamespaces.DEFAULT_KEY_REF

    /**
     * The other namespaces that read the credential [ref]: any field the schema marks as the name of
     * a credential (`role('credential-ref')`) whose value is [ref], outside the two search sections.
     *
     * The search key is not private to search. Both sections default to `DEEPSEEK_API_KEY`, which is
     * the key the DeepSeek model provider (`llm-deepseek`) uses too, so replacing or removing it
     * here changes chat as well. The harness's own page has no remove button; this app does, and
     * says so before it uses it.
     */
    fun otherUsersOf(ref: String, namespaces: Collection<SettingsNamespaceView>): List<String> =
        namespaces
            .filter { it.ns != SettingsNamespaces.WEB_SEARCH && it.ns != SettingsNamespaces.WEB_API }
            .filter { row ->
                settingsFields(row).any { field ->
                    (field.kind as? FieldKind.Text)?.credentialRef == true &&
                        (field.value as? JsonPrimitive)?.contentOrNull == ref
                }
            }
            .map { it.ns }
            .sorted()

    /**
     * The writes that select one API. A target equal to the deployment's own value clears the
     * override instead of storing a copy of it, so the deployment default keeps applying; a field
     * already at its target needs nothing.
     */
    fun switchOps(web: SettingsNamespaceView, searchApi: Boolean): List<SettingsPathOpView> {
        val targets = listOf(
            SEARCH to if (searchApi) SEARCH_API else MESSAGES_SEARCH,
            FETCH to if (searchApi) FETCH_API else HTTP_FETCH,
        )
        val user = web.user as? JsonObject
        return targets.mapNotNull { (field, target) ->
            val overridden = user?.containsKey(field) == true
            when {
                stringIn(web.base, field) == target -> if (overridden) SettingsPathOpView.Unset(listOf(field)) else null
                stringIn(web.value, field) == target && overridden -> null
                else -> SettingsPathOpView.Set(listOf(field), JsonPrimitive(target))
            }
        }
    }

    private fun stringIn(element: JsonElement?, key: String): String? =
        ((element as? JsonObject)?.get(key) as? JsonPrimitive)?.contentOrNull
}

// ---------------------------------------------------------------------------- subagent models

/** One exact provider and model the harness may offer an agent to start a subagent on. */
data class AllowedRoute(val provider: String, val model: String)

/** One row of the allowlist editor: a catalog model joined with the stored routes. */
data class ModelCandidate(
    val route: AllowedRoute,
    val providerName: String,
    val modelName: String,
    /** The harness advertises it now; a stored route that no longer exists stays removable. */
    val available: Boolean,
    val selected: Boolean,
)

/** The stored routes of a `subagent-model-selection-settings` row; anything unreadable is skipped. */
fun allowedRoutes(view: SettingsNamespaceView?): List<AllowedRoute> =
    parseRoutes((view?.value as? JsonObject)?.get("allowedModels"))

/** The routes in an `allowedModels` array, which may be the stored one or one still being written. */
fun parseRoutes(array: JsonElement?): List<AllowedRoute> {
    val list = array as? JsonArray ?: return emptyList()
    return list.mapNotNull { item ->
        val row = item as? JsonObject ?: return@mapNotNull null
        val provider = (row["provider"] as? JsonPrimitive)?.contentOrNull
        val model = (row["model"] as? JsonPrimitive)?.contentOrNull
        if (provider.isNullOrEmpty() || model.isNullOrEmpty()) null else AllowedRoute(provider, model)
    }
}

/** Whether the model-selection switch is on in [view]. */
fun modelSelectionEnabled(view: SettingsNamespaceView?): Boolean =
    ((view?.value as? JsonObject)?.get("enabled") as? JsonPrimitive)?.contentOrNull == "true"

/**
 * The catalog joined with what is stored: every advertised model, then every stored route the
 * catalog no longer advertises, so a retired model can still be taken off the list.
 */
fun modelCandidates(groups: List<ModelProviderGroup>, stored: List<AllowedRoute>): List<ModelCandidate> {
    val selected = stored.toSet()
    val advertised = groups.flatMap { group ->
        group.models.map { model ->
            val route = AllowedRoute(group.id, model.id)
            ModelCandidate(route, group.name, model.name, available = true, selected = route in selected)
        }
    }
    val known = advertised.map { it.route }.toSet()
    val retired = stored.filter { it !in known }.distinct()
        .map { ModelCandidate(it, it.provider, it.model, available = false, selected = true) }
    return advertised + retired
}

/** Whether the catalog offers a model an agent could be allowed to pick. An empty catalog is a real answer. */
fun hasSelectableModels(groups: List<ModelProviderGroup>): Boolean = groups.any { it.models.isNotEmpty() }

/**
 * Whether the model switch cannot be turned on yet: the harness answered, it lists no model, and
 * none is stored. The harness refuses an enabled list with nothing in it, so the switch would never
 * stay on; the page says why instead and points at the Models page.
 */
fun modelSwitchBlocked(catalog: CatalogState, stored: List<AllowedRoute>, enabled: Boolean): Boolean =
    !enabled && stored.isEmpty() && catalog is CatalogState.Ready && !hasSelectableModels(catalog.catalog.groups)

/** What the allowlist's list part shows, decided from the catalog and what is stored. */
sealed interface ModelListView {
    data object Loading : ModelListView

    data object Failed : ModelListView

    /**
     * The harness lists no model: no provider has a working key, so nothing is offered. [retired] are
     * stored routes the catalog no longer advertises, which can still be taken off.
     */
    data class NoModels(val retired: List<ModelCandidate>) : ModelListView

    data class Models(val candidates: List<ModelCandidate>) : ModelListView
}

fun modelListView(catalog: CatalogState, routes: List<AllowedRoute>): ModelListView = when (catalog) {
    CatalogState.Idle, CatalogState.Loading -> ModelListView.Loading
    is CatalogState.Failed -> ModelListView.Failed
    is CatalogState.Ready -> {
        val candidates = modelCandidates(catalog.catalog.groups, routes)
        if (candidates.any { it.available }) ModelListView.Models(candidates)
        else ModelListView.NoModels(candidates)
    }
}

/** What tapping a model does. */
sealed interface RouteToggle {
    /** The writes, and what each field they touch reads as until the harness answers. */
    data class Write(val ops: List<SettingsPathOpView>, val shown: Map<String, JsonElement>) : RouteToggle

    /** The last model of an enabled list: turning the switch off is the way to stop offering models. */
    data object KeepOne : RouteToggle
}

/**
 * The write for tapping [route]. The harness refuses an enabled list with nothing in it, so the
 * last model cannot come off while the switch is on, and the first one chosen after the switch is
 * turned on writes the switch and the list together.
 *
 * @param armed the person turned the switch on, but no model is chosen yet: nothing was written.
 */
fun routeToggle(stored: List<AllowedRoute>, enabled: Boolean, armed: Boolean, route: AllowedRoute): RouteToggle {
    val next = if (route in stored) stored - route else stored + route
    if (enabled && next.isEmpty()) return RouteToggle.KeepOne
    val together = armed && !enabled && next.isNotEmpty()
    val ops = buildList<SettingsPathOpView> {
        add(SettingsPathOpView.Set(listOf("allowedModels"), routesJson(next)))
        if (together) add(SettingsPathOpView.Set(listOf("enabled"), JsonPrimitive(true)))
    }
    val shown = buildMap<String, JsonElement> {
        put("allowedModels", routesJson(next))
        if (together) put("enabled", JsonPrimitive(true))
    }
    return RouteToggle.Write(ops, shown)
}

/** Whether the harness's `subagent-model-selection-settings` schema carries a `defaultModel` field (0.3+). */
fun hasSubagentDefaultModel(view: SettingsNamespaceView?): Boolean =
    (parseSettingsSchema(view?.schema) as? SchemaObject)?.fields?.containsKey("defaultModel") == true

/** The stored default subagent route (`defaultModel`), or null when inheriting the parent agent's model. */
fun defaultSubagentRoute(view: SettingsNamespaceView?): AllowedRoute? =
    parseRoute((view?.value as? JsonObject)?.get("defaultModel"))

/** Parse a single `{provider, model}` object, or null when missing or malformed. */
fun parseRoute(element: JsonElement?): AllowedRoute? {
    val row = element as? JsonObject ?: return null
    val provider = (row["provider"] as? JsonPrimitive)?.contentOrNull
    val model = (row["model"] as? JsonPrimitive)?.contentOrNull
    return if (provider.isNullOrEmpty() || model.isNullOrEmpty()) null else AllowedRoute(provider, model)
}

/** Encode one route as `{provider, model}`. */
fun routeJson(route: AllowedRoute): JsonObject =
    JsonObject(mapOf("provider" to JsonPrimitive(route.provider), "model" to JsonPrimitive(route.model)))

/** Candidates for the default subagent model picker, keeping a retired stored default visible. */
fun defaultModelCandidates(groups: List<ModelProviderGroup>, stored: AllowedRoute?): List<ModelCandidate> =
    modelCandidates(groups, listOfNotNull(stored))

/** The mutation op setting or clearing `defaultModel`. */
fun subagentDefaultOps(route: AllowedRoute?): List<SettingsPathOpView> =
    if (route == null) listOf(SettingsPathOpView.Unset(listOf("defaultModel")))
    else listOf(SettingsPathOpView.Set(listOf("defaultModel"), routeJson(route)))

/** The writes for the switch itself: turning it off keeps the chosen models, as the harness's own page does. */
fun modelSelectionSwitchOps(enable: Boolean): List<SettingsPathOpView> =
    listOf(SettingsPathOpView.Set(listOf("enabled"), JsonPrimitive(enable)))

private fun routesJson(routes: List<AllowedRoute>): JsonElement = JsonArray(routes.map(::routeJson))

// ------------------------------------------------------------ permission & agent preset defaults

/** Options offered for the new-session default permission preset (`custom` excluded). */
fun defaultPermissionOptions(catalog: PermissionCatalog): List<PresetOption> =
    catalog.defaultOptions.ifEmpty { catalog.options }.filterNot { it.value == CUSTOM_PRESET }

/** The default permission preset currently in force, reading the settings row before the catalog fallback. */
fun currentDefaultPermission(view: SettingsNamespaceView?, catalog: PermissionCatalog): String? =
    ((view?.value as? JsonObject)?.get("defaultPreset") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        ?: catalog.defaultPreset?.takeIf { it.isNotBlank() }

/** The default agent preset currently in force, reading `selectedDefault` before the roster's `isDefault` flag. */
fun currentDefaultAgentPreset(view: SettingsNamespaceView?, roster: AgentPresetListValue): String? =
    ((view?.value as? JsonObject)?.get("selectedDefault") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        ?: roster.presets.firstOrNull { it.isDefault }?.id
