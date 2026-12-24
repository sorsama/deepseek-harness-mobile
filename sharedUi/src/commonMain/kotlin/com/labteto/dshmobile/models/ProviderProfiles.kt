package com.labteto.dshmobile.models

import com.labteto.dshmobile.core.settings.SchemaArray
import com.labteto.dshmobile.core.settings.SchemaConst
import com.labteto.dshmobile.core.settings.SchemaDict
import com.labteto.dshmobile.core.settings.SchemaObject
import com.labteto.dshmobile.core.settings.SchemaUnion
import com.labteto.dshmobile.core.settings.SettingsSchema
import com.labteto.dshmobile.core.settings.parseSettingsSchema
import com.labteto.dshmobile.core.wire.dto.LlmDiscoveredModel
import com.labteto.dshmobile.core.wire.dto.SettingsNamespaceView
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

const val PI_AI = "llm-pi-ai"
const val DEFAULT_MODEL = "agent-default-model"
const val GEMINI = "google-generative-ai"

private val routePattern = Regex("[a-z][a-z0-9]*(?:-[a-z0-9]+)*")
private val capacityPattern = Regex("([0-9]+)(?:\\.([0-9]+))?([km]?)")

/** Decimal suffixes, using integer arithmetic so a fractional token can never be rounded up. */
fun capacity(text: String): Long? {
    val (whole, fraction, unit) = capacityPattern.matchEntire(text.trim().lowercase())?.destructured ?: return null
    val digits = when (unit) { "k" -> 3; "m" -> 6; else -> 0 }
    if (fraction.drop(digits).any { it != '0' }) return null
    return (whole + fraction.take(digits).padEnd(digits, '0')).toLongOrNull()?.takeIf { it in 1..9007199254740991L }
}

internal fun SettingsSchema?.options(): List<String> =
    (this as? SchemaUnion)?.members.orEmpty().mapNotNull { ((it as? SchemaConst)?.value as? JsonPrimitive)?.contentOrNull }

internal fun SettingsNamespaceView.profileSchema(): SchemaObject? {
    val root = parseSettingsSchema(schema) as? SchemaObject ?: return null
    return if (ns == PI_AI) (root.fields["providers"] as? SchemaDict)?.inner as? SchemaObject else root
}

/** Untouched fields (including adapter-specific flags) travel with a row even when reordered. */
data class ModelDraft(
    val id: String = "",
    val name: String = "",
    val contextWindow: String = "",
    val maxTokens: String = "",
    val extras: JsonObject = JsonObject(emptyMap()),
) {
    fun field(key: String, value: JsonElement?): ModelDraft =
        copy(extras = JsonObject(if (value == null) extras - key else extras + (key to value)))

    fun encode(): JsonObject = JsonObject(buildMap {
        putAll(extras)
        put("id", JsonPrimitive(id.trim()))
        name.trim().takeIf { it.isNotEmpty() }?.let { put("name", JsonPrimitive(it)) }
        capacity(contextWindow)?.let { put("contextWindow", JsonPrimitive(it)) }
        capacity(maxTokens)?.let { put("maxTokens", JsonPrimitive(it)) }
    })

    companion object {
        fun read(model: JsonObject) = ModelDraft(
            id = model.string("id").orEmpty(),
            name = model.string("name").orEmpty(),
            contextWindow = (model["contextWindow"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
            maxTokens = (model["maxTokens"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
            extras = JsonObject(model - setOf("id", "name", "contextWindow", "maxTokens")),
        )
    }
}

internal fun JsonElement?.models(): List<ModelDraft> =
    (this as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(ModelDraft::read) }

enum class ProfileProblem { Route, Taken, Endpoint, Protocol, MissingModel, Duplicate, Capacity, Efforts, Key, Retry }

/** Snapshot the user layer separately. Resetting the list must unset the override, even when empty. */
data class ProfileDraft(
    val route: String,
    val displayName: String,
    val api: String?,
    val schema: SchemaObject?,
    val original: JsonObject,
    val inherited: List<ModelDraft>,
    val override: List<ModelDraft>?,
    val retry: JsonObject?,
) {
    val models get() = override ?: inherited
    val protocols get() = schema?.fields?.get("api").options()
    val modelSchema get() = (schema?.fields?.get("models") as? SchemaArray)?.inner as? SchemaObject
    val inputKey get() = listOf("input", "inputModalities").firstOrNull { modelSchema?.fields?.containsKey(it) == true }
    val modalities get() = (modelSchema?.fields?.get(inputKey) as? SchemaArray)?.inner.options()
    val levels: List<String> get() {
        val field = modelSchema?.fields?.get("reasoningEfforts") as? SchemaUnion
        val keys = field?.members?.filterIsInstance<SchemaDict>()?.firstOrNull()?.key.options()
        return if (api == GEMINI) keys.filter { it in setOf("minimal", "low", "medium", "high", "xhigh") } else keys
    }

    val retryModes: Map<String, SchemaObject> get() =
        (schema?.fields?.get("retryPolicy") as? SchemaUnion)?.members.orEmpty()
            .filterIsInstance<SchemaObject>().mapNotNull { branch ->
                ((branch.fields["mode"] as? SchemaConst)?.value as? JsonPrimitive)?.contentOrNull?.let { it to branch }
            }.toMap()

    fun fromDiscovery(model: LlmDiscoveredModel): ModelDraft {
        val row = ModelDraft(model.id, model.name.orEmpty(), model.contextWindow?.toString().orEmpty(), model.maxTokens?.toString().orEmpty())
        val input = model.inputModalities.orEmpty().filter { it in modalities }
        val key = inputKey ?: return row
        return if (input.isEmpty()) row else row.field(key, JsonArray(input.map(::JsonPrimitive)))
    }

    fun problem(directory: ProviderDirectory, row: ProviderRow, creating: Boolean, endpoint: String, typed: Boolean): ProfileProblem? {
        if (creating) {
            if (!routePattern.matches(route) || route == "constructor" || route == "prototype") return ProfileProblem.Route
            if (directory.taken(route)) return ProfileProblem.Taken
        }
        val custom = creating || row.declared && row.family == ProviderFamily.PiAi
        if (!baseUrlLooksValid(endpoint) || (custom && endpoint.isBlank() && row.defaultBaseUrl == null)) return ProfileProblem.Endpoint
        if (creating && api !in protocols) return ProfileProblem.Protocol
        val hasUncheckedNamedKey = row.apiKeyEnv != null && directory.credentialError != null
        if (api == GEMINI && !typed && !row.keyStored && !hasUncheckedNamedKey) return ProfileProblem.Key
        if (custom && models.isEmpty()) return ProfileProblem.MissingModel
        // Check edited rows, and also inherited rows when switching to a protocol (Gemini) that narrows reasoning levels.
        val rowsToCheck = override ?: inherited.takeIf { api == GEMINI && api != row.api }
        if (rowsToCheck != null) {
            val seen = mutableSetOf<String>()
            for (model in rowsToCheck) {
                if (model.id.isBlank()) return ProfileProblem.MissingModel
                if (!seen.add(model.id.trim())) return ProfileProblem.Duplicate
                if (listOf(model.contextWindow, model.maxTokens).any { it.isNotBlank() && capacity(it) == null }) return ProfileProblem.Capacity
                val efforts = model.extras["reasoningEfforts"] as? JsonObject ?: continue
                if (efforts.keys.none { it != "off" } || efforts.any { (level, wire) ->
                        (api == GEMINI && (level !in levels || wire != JsonPrimitive(level))) ||
                            !(level == "off" && wire == JsonNull || wire is JsonPrimitive && wire.isString && wire.content.isNotBlank())
                    }) return ProfileProblem.Efforts
            }
        }
        if (retry != null && retry != original["retryPolicy"] && !validRetry(retry, retryModes)) return ProfileProblem.Retry
        return null
    }

    companion object {
        fun open(view: SettingsNamespaceView?, row: ProviderRow): ProfileDraft {
            val path = row.settingsPath
            val schema = view?.profileSchema()
            val user = view?.user.at(path) as? JsonObject ?: JsonObject(emptyMap())
            val inherited = view?.base.at(path + "models") ?: schema?.fields?.get("models")?.meta?.default
                ?: view?.value.at(path + "models")?.takeUnless { "models" in user }
            return ProfileDraft(
                row.provider, user.string("displayName").orEmpty(), row.api, schema, user, inherited.models(),
                user["models"]?.models(), user["retryPolicy"] as? JsonObject,
            )
        }
    }
}

internal fun ProviderDirectory.taken(route: String): Boolean =
    route == ACCOUNT_PROVIDER || route == DEEPSEEK_PROVIDER ||
        rows.any { it.provider == route || it.keyRef == deriveKeyRef(route) } ||
        namespaces[PI_AI]?.let { view ->
            val path = listOf("providers", route)
            view.value.has(path) || view.user.has(path) || view.base.has(path)
        } == true

internal fun customRow(route: String, name: String) = ProviderRow(
    provider = route, displayName = name.trim().ifEmpty { route }, settingsNs = PI_AI, settingsPath = listOf("providers", route),
    active = false, configured = false, removable = false, apiKeyEnv = null, keyRef = deriveKeyRef(route), credential = null,
    baseUrl = null, defaultBaseUrl = null, api = null, declared = true, error = null,
)

private fun validRetry(policy: JsonObject, modes: Map<String, SchemaObject>): Boolean {
    val branch = modes[policy.string("mode")] ?: return false
    val backoff = policy["backoff"] as? JsonObject
    val defaults = branch.fields["backoff"] as? SchemaObject
    fun number(name: String): Double? {
        val value = backoff?.get(name) ?: defaults?.fields?.get(name)?.meta?.default
        return (value as? JsonPrimitive)?.takeUnless { it.isString }?.contentOrNull?.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
    val initial = number("initialDelayMs") ?: return false
    val maximum = number("maxDelayMs") ?: return false
    val jitter = number("jitterRatio") ?: return false
    if (initial <= 0 || initial > maximum || maximum > Int.MAX_VALUE || jitter !in 0.0..1.0) return false
    if ("maxRetries" in policy && (policy["maxRetries"] as? JsonPrimitive)?.content?.toLongOrNull() !in 0..9007199254740991L) return false
    return (policy["retryableCodes"] as? JsonArray)?.isEmpty() != true
}
