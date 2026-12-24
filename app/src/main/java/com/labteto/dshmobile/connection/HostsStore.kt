package com.labteto.dshmobile.connection

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.labteto.dshmobile.DshApplication
import com.labteto.dshmobile.core.rates.BalanceCurrency
import com.labteto.dshmobile.core.wire.WireJson
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.data.LastSessionStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Persists remembered hosts and app settings. */
@Singleton
class HostsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val credentials: RelayCredentialStore,
    @ApplicationContext private val context: Context,
) : LastSessionStore {
    private object Keys {
        val HOSTS = stringPreferencesKey("hosts_json")
        val AUTO_LAST = booleanPreferencesKey("auto_last")
        val AUTO_LAN = booleanPreferencesKey("auto_lan")
        val AUTO_LOOPBACK = booleanPreferencesKey("auto_loopback")
        val AUTO_START_LOOPBACK = booleanPreferencesKey("auto_start_loopback")
        val AUTO_START_BUILT_IN = booleanPreferencesKey("auto_start_built_in")
        val AUTO_RELAY = booleanPreferencesKey("auto_relay")
        val CONNECT_MODE = stringPreferencesKey("connect_mode")
        val BACKGROUND = booleanPreferencesKey("background")
        val NOTIFY_TURN = booleanPreferencesKey("notify_turn")
        val NOTIFY_GOAL = booleanPreferencesKey("notify_goal")
        val NOTIFY_ACTION = booleanPreferencesKey("notify_action")
        val THEME = stringPreferencesKey("theme")
        val THEME_ACCENT = stringPreferencesKey("theme_accent")
        val THEME_CUSTOM_ACCENT = stringPreferencesKey("theme_custom_accent")
        val THEME_AMOLED = booleanPreferencesKey("theme_amoled")
        val THEME_SEASONAL_ENABLED = booleanPreferencesKey("theme_seasonal_enabled")
        val THEME_SEASONAL = stringPreferencesKey("theme_seasonal")
        val FONT_SIZE = stringPreferencesKey("theme_font_size")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
        val LOCALE = stringPreferencesKey("locale")
        val PORTS = stringPreferencesKey("ports_json")
        val LAST_SESSIONS = stringPreferencesKey("last_sessions_json")
        val SESSION_SORT = stringPreferencesKey("session_sort")
        val UNGROUPED_ORDER = stringPreferencesKey("ungrouped_session_order_json")
        val COLLAPSED_PROJECTS = stringPreferencesKey("collapsed_projects_json")
        val UPDATE_CHECK = booleanPreferencesKey("update_check")
        val UPDATE_NOTIFY = booleanPreferencesKey("update_notify")
        val DISMISSED_UPDATE = stringPreferencesKey("dismissed_update")
        val FOLLOW_STREAMING = booleanPreferencesKey("follow_streaming")
        val DEFAULT_DELIVERY_MODE = stringPreferencesKey("default_delivery_mode")
        val AUTO_TRANSLATE_REASONING = booleanPreferencesKey("auto_translate_reasoning")
        val SHOW_UI_ADDONS = booleanPreferencesKey("show_ui_addons")
        val DICTATION_ENABLED = booleanPreferencesKey("dictation_enabled")
        val DICTATION_LANGUAGE = stringPreferencesKey("dictation_language")
        val DICTATION_NOTICE_SEEN = booleanPreferencesKey("dictation_notice_seen")
        val BALANCE_CURRENCY = stringPreferencesKey("balance_currency")
        val REMOTE_BAR_IN_SIDEBAR = booleanPreferencesKey("remote_bar_in_sidebar")
        val REMOTE_BAR_COMPACT = booleanPreferencesKey("remote_bar_compact")
        val CONFIRM_DISCONNECT = booleanPreferencesKey("confirm_disconnect")
    }

    private val hostsSerializer = ListSerializer(HostConfig.serializer())
    private val lastSessionsSerializer = MapSerializer(String.serializer(), String.serializer())

    val hosts: Flow<List<HostConfig>> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.HOSTS] ?: return@map emptyList()
        runCatching {
            WireJson.decodeFromString(hostsSerializer, raw).sortedByDescending { it.lastConnectedAt }
        }.getOrDefault(emptyList())
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        val ports = prefs[Keys.PORTS]
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(3080)
        AppSettings(
            autoConnectLast = prefs[Keys.AUTO_LAST] ?: true,
            autoConnectLan = prefs[Keys.AUTO_LAN] ?: false,
            autoConnectLoopback = prefs[Keys.AUTO_LOOPBACK] ?: true,
            autoStartLoopbackHarness = prefs[Keys.AUTO_START_LOOPBACK] ?: false,
            autoStartBuiltInHarness = prefs[Keys.AUTO_START_BUILT_IN] ?: false,
            autoConnectRelay = prefs[Keys.AUTO_RELAY] ?: false,
            connectMode = ConnectMode.of(prefs[Keys.CONNECT_MODE]),
            keepConnectedInBackground = prefs[Keys.BACKGROUND] ?: false,
            notifyTurnComplete = prefs[Keys.NOTIFY_TURN] ?: true,
            notifyGoal = prefs[Keys.NOTIFY_GOAL] ?: true,
            notifyNeedsAction = prefs[Keys.NOTIFY_ACTION] ?: true,
            themePreference = prefs[Keys.THEME] ?: "system",
            themeAccent = prefs[Keys.THEME_ACCENT] ?: "ink",
            themeCustomAccent = prefs[Keys.THEME_CUSTOM_ACCENT],
            amoledBlack = prefs[Keys.THEME_AMOLED] ?: false,
            seasonalThemeEnabled = prefs[Keys.THEME_SEASONAL_ENABLED]
                ?: (prefs[Keys.THEME_SEASONAL]?.let { it.lowercase() != "none" } ?: false),
            seasonalTheme = prefs[Keys.THEME_SEASONAL]?.takeIf { it.lowercase() != "none" } ?: "winter",
            fontSize = prefs[Keys.FONT_SIZE] ?: "default",
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            hapticStrength = prefs[Keys.HAPTIC_STRENGTH] ?: "normal",
            localeOverride = prefs[Keys.LOCALE],
            knownPorts = ports,
            updateCheckEnabled = prefs[Keys.UPDATE_CHECK] ?: true,
            updateNotifyEnabled = prefs[Keys.UPDATE_NOTIFY] ?: false,
            dismissedUpdate = prefs[Keys.DISMISSED_UPDATE],
            followStreamingReply = prefs[Keys.FOLLOW_STREAMING] ?: true,
            defaultDeliveryMode = normalizeDeliveryMode(prefs[Keys.DEFAULT_DELIVERY_MODE] ?: DELIVERY_QUEUE),
            workStepDisplay = prefs.readWorkStepDisplay(),
            autoTranslateReasoning = prefs[Keys.AUTO_TRANSLATE_REASONING] ?: false,
            showUiAddons = prefs[Keys.SHOW_UI_ADDONS],
            dictationEnabled = prefs[Keys.DICTATION_ENABLED] ?: true,
            dictationLanguage = prefs[Keys.DICTATION_LANGUAGE],
            dictationNoticeSeen = prefs[Keys.DICTATION_NOTICE_SEEN] ?: false,
            balanceCurrency = BalanceCurrency.normalize(prefs[Keys.BALANCE_CURRENCY]),
            remoteBarInSidebar = prefs[Keys.REMOTE_BAR_IN_SIDEBAR] ?: true,
            remoteBarCompact = prefs[Keys.REMOTE_BAR_COMPACT] ?: false,
            confirmDisconnect = prefs[Keys.CONFIRM_DISCONNECT] ?: true,
        )
    }

    suspend fun settingsOnce(): AppSettings = settings.first()

    suspend fun upsertHost(config: HostConfig) {
        val current = hosts.first().toMutableList()
        current.removeAll { it.id == config.id || it.baseUrl == config.baseUrl }
        current.add(0, config)
        persist(current)
    }

    suspend fun touchHost(id: String) {
        val current = hosts.first().map {
            if (it.id == id) it.copy(lastConnectedAt = System.currentTimeMillis()) else it
        }
        persist(current)
    }

    /**
     * Remember (or refresh) one endpoint.
     *
     * The id is stable across reconnects: `host:port` is the identity, so a returning harness keeps
     * the id it already had. Minting a fresh UUID every time made the id useless as a list key and
     * as a handle for anything stored per host. Cached describe fields survive a call that does not
     * supply them.
     */
    suspend fun rememberHost(
        name: String,
        host: String,
        port: Int,
        isLoopback: Boolean,
        useTls: Boolean = false,
        description: HostDescription? = null,
        relay: RelayIdentity? = null,
        basePath: String = "",
    ): HostConfig {
        val existing = hosts.first().firstOrNull { it.baseUrl == harnessBaseUrl(host, port, relay?.useTls ?: useTls, basePath) }
        val config = HostConfig(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = name,
            host = host,
            port = port,
            basePath = basePath,
            isLoopback = isLoopback,
            lastConnectedAt = System.currentTimeMillis(),
            lastHome = description?.home ?: existing?.lastHome,
            // A fresh pairing replaces the whole relay identity rather than merging into it: a
            // re-pair mints a new device id, may move between TLS postures, and can land on a
            // regenerated key. Keeping any of the previous three would leave the record describing
            // two different enrolments at once. A pairing also decides the transport, which is why
            // it outranks the caller's `useTls` here rather than sitting beside it.
            useTls = relay?.useTls ?: useTls,
            relayFingerprint = relay?.fingerprint ?: existing?.relayFingerprint,
            relayDeviceId = relay?.deviceId ?: existing?.relayDeviceId,
            relayTokenExpiresAt = relay?.tokenExpiresAt ?: existing?.relayTokenExpiresAt ?: 0L,
        )
        upsertHost(config)
        return config
    }

    /** Fold a fresh host description into the remembered entry without touching its recency. */
    suspend fun cacheDescription(id: String, description: HostDescription) {
        val current = hosts.first()
        if (current.none { it.id == id }) return
        persist(
            current.map {
                if (it.id == id) {
                    it.copy(lastHome = description.home)
                } else {
                    it
                }
            },
        )
    }

    /**
     * Forget an endpoint, and the credential that went with it.
     *
     * The token is dropped in the same act rather than left to expire. It would otherwise outlive
     * everything that could ever present it, and a stored secret nothing can use is only a liability
     * — the relay's own device entry is revoked from the relay, not from here.
     */
    suspend fun removeHost(id: String) {
        persist(hosts.first().filterNot { it.id == id })
        credentials.remove(id)
    }

    /**
     * The session last opened on the complete endpoint, falling back to its legacy host:port key
     * for saved data from before proxy roots and TLS became part of session history identity.
     */
    override suspend fun lastSessionId(host: HostConfig): String? = host.rememberedSession(lastSessions())

    /** Remember [sessionId] as the landing session for [hostKey], keeping the newest 8 hosts. */
    override suspend fun setLastSessionId(hostKey: String, sessionId: String) {
        val next = LinkedHashMap<String, String>()
        next[hostKey] = sessionId
        lastSessions().forEach { (key, value) -> if (key != hostKey) next[key] = value }
        val trimmed = next.entries.take(MAX_REMEMBERED_HOSTS).associate { it.key to it.value }
        dataStore.edit { it[Keys.LAST_SESSIONS] = WireJson.encodeToString(lastSessionsSerializer, trimmed) }
    }

    /** Forget every remembered landing session (the Settings "clear data" action). */
    suspend fun clearLastSessions() {
        dataStore.edit { it.remove(Keys.LAST_SESSIONS) }
    }

    private suspend fun lastSessions(): Map<String, String> {
        val raw = dataStore.data.first()[Keys.LAST_SESSIONS] ?: return emptyMap()
        return runCatching { WireJson.decodeFromString(lastSessionsSerializer, raw) }.getOrDefault(emptyMap())
    }

    /**
     * Drawer session ordering: `"manual"` follows the workspace order, `"updated"` sorts by recency,
     * `"project"` groups under each workspace's header. Anything else reads as manual.
     */
    val sessionSort: Flow<String> = dataStore.data.map { it[Keys.SESSION_SORT] ?: "manual" }

    suspend fun setSessionSort(value: String) {
        dataStore.edit { it[Keys.SESSION_SORT] = value }
    }

    private val perHostListSerializer = MapSerializer(String.serializer(), ListSerializer(String.serializer()))

    private fun perHostList(raw: String?): Map<String, List<String>> =
        raw?.let { runCatching { WireJson.decodeFromString(perHostListSerializer, it) }.getOrNull() } ?: emptyMap()

    /** Write [ids] under [hostKey], newest host first, keeping only the last few hosts. */
    private fun withHostList(raw: String?, hostKey: String, ids: List<String>?): String {
        val next = LinkedHashMap<String, List<String>>()
        if (ids != null) next[hostKey] = ids
        perHostList(raw).forEach { (key, value) -> if (key != hostKey) next[key] = value }
        val trimmed = next.entries.take(MAX_REMEMBERED_HOSTS).associate { it.key to it.value }
        return WireJson.encodeToString(perHostListSerializer, trimmed)
    }

    /**
     * The order the reader gave the sessions that belong to no workspace on [hostKey].
     *
     * The harness keeps an order only for sessions inside a workspace, so a session without one has
     * nowhere on the host to be moved to. The order lives here instead, per host, as the ids in the
     * reader's arrangement. Ids of sessions that no longer exist are harmless and ignored by the
     * drawer.
     */
    fun ungroupedOrder(hostKey: String?): Flow<List<String>> = dataStore.data.map { prefs ->
        hostKey?.let { perHostList(prefs[Keys.UNGROUPED_ORDER])[it] }.orEmpty()
    }

    suspend fun setUngroupedOrder(hostKey: String, ids: List<String>) {
        dataStore.edit { it[Keys.UNGROUPED_ORDER] = withHostList(it[Keys.UNGROUPED_ORDER], hostKey, ids.take(MAX_ORDERED_SESSIONS)) }
    }

    /** The projects (workspace ids, or the "other" group's key) the reader folded shut on [hostKey]. */
    fun collapsedProjects(hostKey: String?): Flow<Set<String>> = dataStore.data.map { prefs ->
        hostKey?.let { perHostList(prefs[Keys.COLLAPSED_PROJECTS])[it] }.orEmpty().toSet()
    }

    suspend fun setProjectCollapsed(hostKey: String, projectKey: String, collapsed: Boolean) {
        dataStore.edit { prefs ->
            val current = perHostList(prefs[Keys.COLLAPSED_PROJECTS])[hostKey].orEmpty()
            val next = if (collapsed) (current + projectKey).distinct() else current - projectKey
            prefs[Keys.COLLAPSED_PROJECTS] = withHostList(prefs[Keys.COLLAPSED_PROJECTS], hostKey, next)
        }
    }

    /** Remember that this release was declined, so it is not offered again. */
    suspend fun setDismissedUpdate(version: String) {
        dataStore.edit { it[Keys.DISMISSED_UPDATE] = version }
    }

    suspend fun addKnownPort(port: Int) {
        val s = settingsOnce()
        val ports = (s.knownPorts + port).distinct().take(8)
        dataStore.edit { it[Keys.PORTS] = ports.joinToString(",") }
    }

    suspend fun setSetting(transform: (AppSettings) -> AppSettings) {
        val next = transform(settingsOnce())
        // Mirrored out to SharedPreferences as well: the scheme has to be readable before any
        // activity exists, and DataStore cannot be read from there. See DshApplication.
        DshApplication.storeThemePreference(context, next.themePreference)
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_LAST] = next.autoConnectLast
            prefs[Keys.AUTO_LAN] = next.autoConnectLan
            prefs[Keys.AUTO_LOOPBACK] = next.autoConnectLoopback
            prefs[Keys.AUTO_START_LOOPBACK] = next.autoStartLoopbackHarness
            prefs[Keys.AUTO_START_BUILT_IN] = next.autoStartBuiltInHarness
            prefs[Keys.AUTO_RELAY] = next.autoConnectRelay
            prefs[Keys.CONNECT_MODE] = next.connectMode
            prefs[Keys.BACKGROUND] = next.keepConnectedInBackground
            prefs[Keys.NOTIFY_TURN] = next.notifyTurnComplete
            prefs[Keys.NOTIFY_GOAL] = next.notifyGoal
            prefs[Keys.NOTIFY_ACTION] = next.notifyNeedsAction
            prefs[Keys.THEME] = next.themePreference
            prefs[Keys.THEME_ACCENT] = next.themeAccent
            next.themeCustomAccent?.let { prefs[Keys.THEME_CUSTOM_ACCENT] = it } ?: prefs.remove(Keys.THEME_CUSTOM_ACCENT)
            prefs[Keys.THEME_AMOLED] = next.amoledBlack
            prefs[Keys.THEME_SEASONAL_ENABLED] = next.seasonalThemeEnabled
            prefs[Keys.THEME_SEASONAL] = next.seasonalTheme
            prefs[Keys.FONT_SIZE] = next.fontSize
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.HAPTIC_STRENGTH] = next.hapticStrength
            prefs[Keys.UPDATE_CHECK] = next.updateCheckEnabled
            prefs[Keys.UPDATE_NOTIFY] = next.updateNotifyEnabled
            prefs[Keys.FOLLOW_STREAMING] = next.followStreamingReply
            prefs[Keys.DEFAULT_DELIVERY_MODE] = normalizeDeliveryMode(next.defaultDeliveryMode)
            prefs.writeWorkStepDisplay(next.workStepDisplay)
            prefs[Keys.AUTO_TRANSLATE_REASONING] = next.autoTranslateReasoning
            // Absent until someone sets it, so the memory-based default keeps applying until then.
            next.showUiAddons?.let { prefs[Keys.SHOW_UI_ADDONS] = it } ?: prefs.remove(Keys.SHOW_UI_ADDONS)
            prefs[Keys.DICTATION_ENABLED] = next.dictationEnabled
            next.dictationLanguage?.let { prefs[Keys.DICTATION_LANGUAGE] = it } ?: prefs.remove(Keys.DICTATION_LANGUAGE)
            prefs[Keys.DICTATION_NOTICE_SEEN] = next.dictationNoticeSeen
            prefs[Keys.BALANCE_CURRENCY] = BalanceCurrency.normalize(next.balanceCurrency)
            prefs[Keys.REMOTE_BAR_IN_SIDEBAR] = next.remoteBarInSidebar
            prefs[Keys.REMOTE_BAR_COMPACT] = next.remoteBarCompact
            prefs[Keys.CONFIRM_DISCONNECT] = next.confirmDisconnect
            next.localeOverride?.let { prefs[Keys.LOCALE] = it } ?: prefs.remove(Keys.LOCALE)
        }
    }

    /**
     * Decide the connect mode once, on first run, and never again.
     *
     * Every [setSetting] writes the mode back, so an install that has been used even once carries a
     * stored value and [default] is never consulted for it. The write is conditional inside the
     * edit, so two callers racing on a fresh install cannot each pick differently.
     *
     * @return the mode in effect afterwards.
     */
    suspend fun setConnectModeIfUnset(default: suspend () -> String): String {
        val stored = dataStore.data.first()[Keys.CONNECT_MODE]
        if (stored != null) return ConnectMode.of(stored)
        val chosen = ConnectMode.of(default())
        dataStore.edit { prefs ->
            if (prefs[Keys.CONNECT_MODE] == null) prefs[Keys.CONNECT_MODE] = chosen
        }
        return ConnectMode.of(dataStore.data.first()[Keys.CONNECT_MODE])
    }

    /**
     * The remembered record for the harness on this device at [port], created when there is none.
     *
     * Deliberately not [rememberHost]: that stamps "connected just now", and this record has to
     * exist *before* the first connection — the sign-in exchange stores its cookie against the
     * record's id — so a fresh one is inserted with no recency at all. An existing record, with
     * its history, is returned untouched.
     */
    suspend fun ensureLoopbackHost(port: Int): HostConfig {
        val existing = hosts.first().firstOrNull { it.host == LOOPBACK_HOST && it.port == port }
        if (existing != null) return existing
        val config = HostConfig(
            id = UUID.randomUUID().toString(),
            name = LOOPBACK_HOST,
            host = LOOPBACK_HOST,
            port = port,
            isLoopback = true,
            lastConnectedAt = 0L,
        )
        upsertHost(config)
        return config
    }

    private suspend fun persist(list: List<HostConfig>) {
        dataStore.edit { it[Keys.HOSTS] = WireJson.encodeToString(hostsSerializer, list) }
    }

    private companion object {
        /** Bound on the remembered-session map, matching the known-port cap. */
        const val MAX_REMEMBERED_HOSTS = 8

        /** Bound on one host's saved ungrouped order, so a long-lived install cannot grow it forever. */
        const val MAX_ORDERED_SESSIONS = 500

        /** The address "this phone" mode reaches; the harness trusts it without configuration. */
        const val LOOPBACK_HOST = "127.0.0.1"
    }
}
