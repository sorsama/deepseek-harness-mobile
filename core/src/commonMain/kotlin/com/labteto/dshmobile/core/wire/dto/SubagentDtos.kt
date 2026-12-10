@file:OptIn(
    kotlinx.serialization.InternalSerializationApi::class,
)

package com.labteto.dshmobile.core.wire.dto

import com.labteto.dshmobile.core.wire.decodeFromJsonElement
import com.labteto.dshmobile.core.wire.encodeToJsonElement
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Subagents-domain DTOs, ported from `packages/subagent/subagent/src/control-types.ts` and
 * `packages/subagent/subagent/src/types.ts` (v0.1.3-alpha.1).
 */

/**
 * Healthy and diagnostic durable catalog rows (`subagent.list`).
 *
 * The union discriminates on `kind` first ('child' | 'diagnostic'); within `child`, `mode`
 * splits one-shot from continuable (the harness sub-discriminant). A custom serializer ports
 * that two-level dispatch exactly; unknown kinds fall back to [UnknownSubagentListEntry].
 */
@Serializable(with = SubagentListEntrySerializer::class)
sealed class SubagentListEntry {
    /** The wire `kind` discriminant. */
    abstract val kind: String

    /** A healthy one-shot child (`kind: 'child'`, `mode: 'one-shot'`). */
    @Serializable
    data class ChildOneShot(
        @SerialName("id") val id: String,
        /** Whether the child Agent driver is running at the Host sampling boundary. */
        @SerialName("activity") val activity: String,
        /** Whether a direct descendant has durable `origin: 'subagent'`. */
        @SerialName("hasChildren") val hasChildren: Boolean,
        @SerialName("mode") val mode: String = "one-shot",
        @SerialName("label") val label: String? = null,
    ) : SubagentListEntry() {
        override val kind: String get() = "child"
    }

    /** External execution identity, without a local session to browse or continue. */
    @Serializable
    data class ChildExternal(
        @SerialName("id") val id: String,
        @SerialName("activity") val activity: String,
        @SerialName("hasChildren") val hasChildren: Boolean = false,
        @SerialName("mode") val mode: String = "external",
        @SerialName("label") val label: String? = null,
        /** The name the parent knows this child by (harness 0.2.2-rc.2); absent on older entries. */
        @SerialName("name") val name: String? = null,
    ) : SubagentListEntry() {
        override val kind: String get() = "child"
    }

    /** A healthy continuable child (`kind: 'child'`, `mode: 'continuable'`). */
    @Serializable
    data class ChildContinuable(
        @SerialName("id") val id: String,
        @SerialName("activity") val activity: String,
        @SerialName("hasChildren") val hasChildren: Boolean,
        @SerialName("mode") val mode: String = "continuable",
        @SerialName("label") val label: String,
        /** The name the parent knows this child by (harness 0.2.2-rc.2); absent on older entries. */
        @SerialName("name") val name: String? = null,
    ) : SubagentListEntry() {
        override val kind: String get() = "child"
    }

    /** A durable row whose transcript cannot be classified by this runtime. */
    @Serializable
    data class Diagnostic(
        @SerialName("id") val id: String,
        @SerialName("reason") val reason: String,
    ) : SubagentListEntry() {
        override val kind: String get() = "diagnostic"
    }
}

/** A catalog row of an unknown `kind`; the complete raw row is preserved. */
data class UnknownSubagentListEntry(
    override val kind: String,
    val raw: JsonElement,
) : SubagentListEntry()

/** Custom two-level (kind → mode) serializer for [SubagentListEntry]. */
object SubagentListEntrySerializer : KSerializer<SubagentListEntry> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("SubagentListEntry") {
        element("kind", String.serializer().descriptor)
        element("id", String.serializer().descriptor, isOptional = true)
        element("mode", String.serializer().descriptor, isOptional = true)
        element("reason", String.serializer().descriptor, isOptional = true)
    }

    override fun serialize(encoder: Encoder, value: SubagentListEntry) {
        val json: JsonElement = when (value) {
            is SubagentListEntry.ChildOneShot ->
                encodeToJsonElement(SubagentListEntry.ChildOneShot.serializer(), value).withKind(value.kind)
            is SubagentListEntry.ChildContinuable ->
                encodeToJsonElement(SubagentListEntry.ChildContinuable.serializer(), value).withKind(value.kind)
            is SubagentListEntry.ChildExternal ->
                encodeToJsonElement(SubagentListEntry.ChildExternal.serializer(), value).withKind(value.kind)
            is SubagentListEntry.Diagnostic ->
                encodeToJsonElement(SubagentListEntry.Diagnostic.serializer(), value).withKind(value.kind)
            is UnknownSubagentListEntry -> value.raw
        }
        (encoder as JsonEncoder).encodeJsonElement(json)
    }

    override fun deserialize(decoder: Decoder): SubagentListEntry {
        val json = (decoder as JsonDecoder).decodeJsonElement().jsonObject
        val kind = json["kind"]?.jsonPrimitive?.contentOrNull ?: ""
        return when (kind) {
            "child" -> {
                val mode = json["mode"]?.jsonPrimitive?.contentOrNull
                if (mode == "continuable") {
                    decodeFromJsonElement(SubagentListEntry.ChildContinuable.serializer(), json)
                } else if (mode == "external") {
                    decodeFromJsonElement(SubagentListEntry.ChildExternal.serializer(), json)
                } else {
                    decodeFromJsonElement(SubagentListEntry.ChildOneShot.serializer(), json)
                }
            }
            "diagnostic" -> decodeFromJsonElement(SubagentListEntry.Diagnostic.serializer(), json)
            else -> UnknownSubagentListEntry(kind, json)
        }
    }
}

/**
 * Concrete serializers omit the computed [SubagentListEntry.kind]; restore it for the wire.
 * `mode` distinguishes child subtypes and survives because `WireJson` encodes defaults.
 */
private fun JsonElement.withKind(kind: String): JsonElement = JsonObject(
    linkedMapOf<String, JsonElement>().apply {
        putAll(this@withKind.jsonObject)
        put("kind", JsonPrimitive(kind))
    },
)

/**
 * One row of the parent's `subagentCatalog` projection (harness 0.1.7), which replaced
 * `subagents/list`: membership only, in creation order. Whether a child is running is not part of
 * it; that comes from the child's own session row.
 */
@Serializable
data class SubagentCatalogEntry(
    @SerialName("id") val id: String,
    @SerialName("createdAt") val createdAt: Long = 0,
    /** `one-shot`, `continuable`, `external`, or `unknown`. External runs have no local transcript. */
    @SerialName("mode") val mode: String = "unknown",
    @SerialName("label") val label: String? = null,
    /**
     * The name the parent's agents address this child by, unique among the parent's children
     * (harness 0.2.2-rc.2). A one-shot child has none, and neither does a row written before names.
     */
    @SerialName("name") val name: String? = null,
)

/**
 * The `subagentCatalog` projection value as the rows the subagent sheet already renders.
 *
 * [running] answers whether a child session is running, from the session list and
 * `api-session/status`; a child it knows nothing about reads as inactive. A child of `unknown`
 * mode has no transcript this client can open, so it becomes a [SubagentListEntry.Diagnostic],
 * which the sheet shows without offering to open it. Rows that do not decode are skipped rather
 * than failing the list. Null when [value] is not a catalog at all.
 */
fun subagentEntriesFromCatalog(value: JsonElement?, running: (String) -> Boolean): List<SubagentListEntry>? {
    val rows = value as? kotlinx.serialization.json.JsonArray ?: return null
    return rows.mapNotNull { row ->
        val entry = runCatching { decodeFromJsonElement(SubagentCatalogEntry.serializer(), row) }.getOrNull()
            ?: return@mapNotNull null
        val activity = if (running(entry.id)) "running" else "inactive"
        when (entry.mode) {
            "continuable" -> SubagentListEntry.ChildContinuable(
                id = entry.id, activity = activity, hasChildren = false, label = entry.label ?: entry.id,
                name = entry.name,
            )
            "external" -> SubagentListEntry.ChildExternal(
                id = entry.id, activity = activity, label = entry.label, name = entry.name,
            )
            "one-shot" -> SubagentListEntry.ChildOneShot(
                id = entry.id, activity = activity, hasChildren = false, label = entry.label,
            )
            else -> SubagentListEntry.Diagnostic(id = entry.id, reason = entry.label ?: entry.mode)
        }
    }
}

/** The session id of a catalog row, or null for a row of a kind this client does not know. */
fun subagentEntryId(entry: SubagentListEntry): String? = when (entry) {
    is SubagentListEntry.ChildExternal -> entry.id
    is SubagentListEntry.ChildOneShot -> entry.id
    is SubagentListEntry.ChildContinuable -> entry.id
    is SubagentListEntry.Diagnostic -> entry.id
    is UnknownSubagentListEntry -> null
}

/** The name the parent addresses a catalog row by, when the harness records one. */
fun subagentEntryName(entry: SubagentListEntry): String? = when (entry) {
    is SubagentListEntry.ChildExternal -> entry.name
    is SubagentListEntry.ChildContinuable -> entry.name
    else -> null
}

/**
 * The child a `subagent` call's receipt refers to, among the calling session's [entries].
 *
 * Until harness 0.2.2-rc.1 the receipt (`started subagent <id>`) carried the child's session id.
 * From rc.2 it carries the child's name instead: one segment for a child of the root session
 * (`agent-1`), a slash path for one started deeper in the tree (`reviewer/checker`). Either way
 * the child is a direct child of the session whose transcript holds the receipt, and the catalog
 * names its children by the last segment. An id is matched first, so an older harness reads as it
 * always did; null when nothing in the catalog answers to [reference].
 */
fun resolveSubagentReference(entries: List<SubagentListEntry>, reference: String): SubagentListEntry? {
    entries.firstOrNull { subagentEntryId(it) == reference }?.let { return it }
    val name = reference.substringAfterLast('/').takeIf { it.isNotEmpty() } ?: return null
    return entries.firstOrNull { subagentEntryName(it) == name }
}

/** Complete direct-child catalog plus the delivery-time parent availability hint. */
@Serializable
data class SubagentCatalog(
    @SerialName("entries") val entries: List<SubagentListEntry> = emptyList(),
    @SerialName("parentAvailable") val parentAvailable: Boolean,
)

/** Durable parent/child address that selects subagent transport in the client. */
@Serializable
data class SubagentAddress(
    @SerialName("parentSessionId") val parentSessionId: String,
    @SerialName("childSessionId") val childSessionId: String,
    /** 'one-shot' | 'continuable'. */
    @SerialName("mode") val mode: String,
)

/** Request payload of `subagent.list`. */
@Serializable
data class SubagentListRequest(
    @SerialName("parentSessionId") val parentSessionId: String,
)

/** Request payload of `subagents/prompt` (continuable children only). */
@Serializable
data class SubagentPromptRequest(
    /**
     * Identity of this one human message, minted by the sender before the call. Host-required.
     *
     * Carries the same `session-request-id` brand an ordinary session prompt does, so a child
     * message and a session message share one identity vocabulary.
     */
    @SerialName("requestId") val requestId: String,
    @SerialName("delivery") val delivery: String = "queue",
    @SerialName("parentSessionId") val parentSessionId: String,
    @SerialName("childSessionId") val childSessionId: String,
    @SerialName("mode") val mode: String = "continuable",
    /**
     * Browser prompt parts, the same vocabulary `session/prompt` takes. Since harness 0.1.2-alpha.3
     * the host admits image parts before delivery; file parts are refused for a child
     * (`SUBAGENT_FILE_UNSUPPORTED`).
     */
    @SerialName("content") val content: List<PromptContentPart> = emptyList(),
    /** Optional browser zone sampled for this exact human prompt. */
    @SerialName("clientTimeZone") val clientTimeZone: String? = null,
)

/** Value of `subagent.prompt` (the inbox receipt). */
@Serializable
data class SubagentPromptValue(
    @SerialName("messageId") val messageId: String,
)

/** Request payload of `subagent.interrupt` (continuable children only). */
@Serializable
data class SubagentInterruptRequest(
    @SerialName("parentSessionId") val parentSessionId: String,
    @SerialName("childSessionId") val childSessionId: String,
    @SerialName("mode") val mode: String = "continuable",
)

/** Value of `subagent.interrupt`. */
@Serializable
data class SubagentInterruptValue(
    @SerialName("accepted") val accepted: Boolean = true,
)
