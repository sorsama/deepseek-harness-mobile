package com.labteto.dshmobile.core.wire.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/**
 * Settings-domain DTOs, ported from `packages/host/apiproxy/src/api/settings.schema.ts` and
 * `packages/host/apiproxy/src/api/settings.ts` (v0.1.1-rc.2).
 */

/** One redacted secret slot. */
@Serializable
data class SettingsSecretView(
    @SerialName("path") val path: List<String> = emptyList(),
    @SerialName("set") val set: Boolean,
)

/** SettingsNamespaceView row of settings.describe and the write responses. */
@Serializable
data class SettingsNamespaceView(
    @SerialName("ns") val ns: String,
    /**
     * Namespace schema: a serialized Schemastery graph (`{uid, refs}`), read by
     * `core.settings.parseSettingsSchema`. A missing one decodes as JSON null and reads as "no
     * schema", so a harness that omits it still lists the namespace.
     */
    @SerialName("schema") val schema: JsonElement = JsonNull,
    /** Effective value (opaque). */
    @SerialName("value") val value: JsonElement = JsonObject(emptyMap()),
    /** Base (deployment) value, when layered. */
    @SerialName("base") val base: JsonElement? = null,
    /** User override value, when layered. */
    @SerialName("user") val user: JsonElement? = null,
    /** 'live' or 'restart' — when the effective value applies. */
    @SerialName("applies") val applies: String = "live",
    @SerialName("secrets") val secrets: List<SettingsSecretView> = emptyList(),
    @SerialName("revision") val revision: Long = 0,
    /**
     * Whether the harness lets a client generate a page for this namespace when it has no page of
     * its own. False for the namespaces another surface owns (the models, the theme); a harness
     * that predates the field is read as true.
     */
    @SerialName("autoGenerate") val autoGenerate: Boolean = true,
)

/** Value of `settings.describe`. */
@Serializable
data class SettingsDescribeValue(
    @SerialName("writable") val writable: Boolean,
    @SerialName("hasDocument") val hasDocument: Boolean,
    @SerialName("namespaces") val namespaces: List<SettingsNamespaceView> = emptyList(),
)

/** Value of `settings.openDocument`. */
@Serializable
data class SettingsOpenDocumentValue(
    @SerialName("opened") val opened: Boolean = true,
)

/** One path-addressed edit of settings.mutate. */
@Serializable
@kotlinx.serialization.json.JsonClassDiscriminator("op")
sealed class SettingsPathOp {
    @Serializable
    @SerialName("set")
    data class Set(
        @SerialName("path") val path: List<String>,
        @SerialName("value") val value: JsonElement,
    ) : SettingsPathOp()

    @Serializable
    @SerialName("unset")
    data class Unset(
        @SerialName("path") val path: List<String>,
    ) : SettingsPathOp()
}

// ---- settings.* request payloads ----

/** Request payload of `settings.update`. */
@Serializable
data class SettingsUpdateRequest(
    @SerialName("ns") val ns: String,
    @SerialName("patch") val patch: Map<String, JsonElement> = emptyMap(),
    @SerialName("expectedRevision") val expectedRevision: Long? = null,
)

/** Request payload of `settings.replace`. */
@Serializable
data class SettingsReplaceRequest(
    @SerialName("ns") val ns: String,
    @SerialName("section") val section: Map<String, JsonElement> = emptyMap(),
    @SerialName("expectedRevision") val expectedRevision: Long? = null,
)

/** Request payload of `settings.mutate`. */
@Serializable
data class SettingsMutateRequest(
    @SerialName("ns") val ns: String,
    @SerialName("ops") val ops: List<SettingsPathOp> = emptyList(),
    @SerialName("expectedRevision") val expectedRevision: Long? = null,
)

// ---- settings.* response values ----
// The schema declares every write response as the namespace's new redacted view
// (settingsNamespaceViewSchema), so update/replace/mutate share the namespace view shape.

/** Value of `settings.update` (the namespace's new redacted view). */
typealias SettingsUpdateValue = SettingsNamespaceView

/** Value of `settings.replace` (the namespace's new redacted view). */
typealias SettingsReplaceValue = SettingsNamespaceView

/** Value of `settings.mutate` (the namespace's new redacted view). */
typealias SettingsMutateValue = SettingsNamespaceView

/**
 * One path-addressed edit of `settings/mutate`.
 *
 * The same shape [SettingsPathOp] carried through 0.1.1, under the name the host now uses. It is
 * a separate declaration rather than a typealias because it is serialized as a standalone
 * argument now: `settings/mutate` takes `ns`, `ops` and `expectedRevision` as flat named
 * arguments rather than one request object.
 */
@Serializable
@kotlinx.serialization.json.JsonClassDiscriminator("op")
sealed class SettingsPathOpView {
    @Serializable
    @SerialName("set")
    data class Set(
        @SerialName("path") val path: List<String>,
        @SerialName("value") val value: JsonElement,
    ) : SettingsPathOpView()

    @Serializable
    @SerialName("unset")
    data class Unset(
        @SerialName("path") val path: List<String>,
    ) : SettingsPathOpView()
}

// ---- web/listProviders (harness 0.3+) ----

/** One registered search or fetch provider from `web/listProviders`. */
@Serializable
data class WebProviderInfo(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String? = null,
    /** Either a plain string or a locale map (`{"en": "...", "zh": "..."}`). */
    @SerialName("description") val description: JsonElement? = null,
)

/** Registered search and fetch providers from `web/listProviders`. */
@Serializable
data class WebProviderList(
    @SerialName("search") val search: List<WebProviderInfo> = emptyList(),
    @SerialName("fetch") val fetch: List<WebProviderInfo> = emptyList(),
)
