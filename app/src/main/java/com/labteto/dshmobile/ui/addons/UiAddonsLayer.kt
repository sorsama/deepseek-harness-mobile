package com.labteto.dshmobile.ui.addons

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.connection.AppSettings
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.HarnessSessionStore
import com.labteto.dshmobile.connection.HostsStore
import com.labteto.dshmobile.connection.RelayHandoffOutcome
import com.labteto.dshmobile.connection.RelaySessionHandoff
import com.labteto.dshmobile.core.uisync.uiSyncDiscoveryNeed
import com.labteto.dshmobile.core.uisync.uiSyncPluginFingerprint
import com.labteto.dshmobile.ui.LocalSessionStore
import com.labteto.dshmobile.ui.components.HoldAction
import com.labteto.dshmobile.ui.components.HoldMenu
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.rememberHostsStore
import com.labteto.dshmobile.ui.screens.addons.UiAddonsScreen
import com.labteto.dshmobile.ui.theme.LocalThemeCustomization
import com.labteto.dshmobile.ui.theme.isDsDark
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlin.math.roundToInt

/** The activity's add-on layer, for the chat to report itself to; null outside the app's root. */
internal val LocalUiAddonsHost = staticCompositionLocalOf<UiAddonsHost?> { null }

/** Where the chat's top bar ends and its composer starts, measured by the chat itself; null outside a layer. */
internal val LocalUiAddonsChrome = staticCompositionLocalOf<UiAddonsChrome?> { null }

/** The chat's chrome, in root pixels, as the chat measured it last. */
@Stable
internal class UiAddonsChrome {
    /** Top of the conversation area, just below the top bar. */
    var contentTop by mutableStateOf<Float?>(null)

    /** The composer block: the field and what sits directly above it. */
    var composer by mutableStateOf<Rect?>(null)

    /** The viewport the chat's tabs share, the transcript's: everything the reader acts on below it is native chrome. */
    var tabArea by mutableStateOf<Rect?>(null)

    /** Room the transcript leaves at its ends for the add-ons drawn over them, in pixels ([uiAddonsRoom]). */
    var room by mutableStateOf(UiAddonsRoom.None)
}

/** Reports the transcript's viewport to the add-on layer; nothing outside one. */
internal fun Modifier.uiAddonsTabArea(chrome: UiAddonsChrome?): Modifier =
    if (chrome == null) this else onGloballyPositioned { chrome.tabArea = it.boundsInRoot() }

/** Reports the top of the conversation area to the add-on layer; nothing outside one. */
internal fun Modifier.uiAddonsContentTop(chrome: UiAddonsChrome?): Modifier =
    if (chrome == null) this else onGloballyPositioned { chrome.contentTop = it.boundsInRoot().top }

/** Reports the composer block to the add-on layer; nothing outside one. */
internal fun Modifier.uiAddonsComposer(chrome: UiAddonsChrome?): Modifier =
    if (chrome == null) this else onGloballyPositioned { chrome.composer = it.boundsInRoot() }

@EntryPoint
@InstallIn(SingletonComponent::class)
interface UiAddonsEntryPoint {
    /** Named for this entry point alone: two entry points with one getter name clash in Hilt. */
    fun uiAddonsHarnessSessions(): HarnessSessionStore

    fun uiAddonsHostsStore(): HostsStore

    fun uiAddonsRelayHandoff(): RelaySessionHandoff
}

/**
 * Whether "Show plugin add-ons" reads as on where nobody has set it, for this device: 6 GB of memory
 * or more, and not a low-RAM phone (see [uiAddonsDefaultOn]).
 */
internal fun uiAddonsDefaultOn(context: Context): Boolean {
    val manager = context.getSystemService(ActivityManager::class.java) ?: return false
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return uiAddonsDefaultOn(info.totalMem, manager.isLowRamDevice)
}

/**
 * The activity's add-on layer: made once per activity at the root, destroyed with it.
 *
 * It follows the connection from here, not from the chat, so a host switch or a disconnect takes the
 * page down even while Settings is open: the page belongs to a host, and nothing of one host's page
 * may survive into another's.
 */
@Composable
internal fun rememberUiAddonsHost(): UiAddonsHost? {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? ComponentActivity } ?: return null
    val store = LocalSessionStore.current
    val entry = remember(context) { EntryPointAccessors.fromApplication(context.applicationContext, UiAddonsEntryPoint::class.java) }
    val sessions = remember(entry) { entry.uiAddonsHarnessSessions() }
    val relayHandoff = remember(entry) { entry.uiAddonsRelayHandoff() }
    val records = remember(context) { UiAddonsDiscoveryRecords(context) }
    val host = remember(activity, store) {
        UiAddonsHost(activity, store.uiAddons, store.uiAddonsDiscovery, records, refreshStore = { store.uiAddonsSettings.refresh() }) handoff@{ target ->
            // Only for the relay the page belongs to: a host switch while the code was on its way drops it.
            val config = store.connectionState.value.host
                ?.takeIf { it.isRelay && uiAddonsTarget(it, null)?.key == target.key }
                ?: return@handoff RelayHandoffOutcome.Failed("host changed")
            relayHandoff.open(config)
        }
    }
    DisposableEffect(host) { onDispose { host.destroy() } }
    // The connection itself, not through the lifecycle: a drop and a recovery while the app is in the
    // background still count (a page that lived through them is loaded again, see UiAddonsRecovery).
    LaunchedEffect(host, store) {
        store.connectionState.collect { state ->
            host.onConnection(
                hostKey = state.host?.let { uiAddonsHostKey(it) },
                connected = state.phase == ConnectionPhase.CONNECTED,
                loopback = state.host?.isLoopback == true,
            )
        }
    }

    val connection by store.connectionState.collectAsStateWithLifecycle()
    val available by store.uiAddonsAvailable.collectAsStateWithLifecycle()
    val addonSettings by store.uiAddonsSettings.state.collectAsStateWithLifecycle()
    val appSettings by remember(entry) { entry.uiAddonsHostsStore().settings }.collectAsStateWithLifecycle(initialValue = null)
    val defaultOn = remember(context) { uiAddonsDefaultOn(context) }
    // Off until the stored settings are read: a page is never made on a guess.
    val enabled = appSettings?.let { it.showUiAddons ?: defaultOn } ?: false
    val config = connection.host
    var cookie by remember(config?.id, config?.baseUrl) { mutableStateOf<String?>(null) }
    LaunchedEffect(config?.id, config?.baseUrl, config?.isRelay) {
        // A relay needs none: the page signs in through the relay's own handoff.
        cookie = config?.takeIf { !it.isRelay }?.let { sessions.cookie(it.id) }
    }
    val target = remember(config, cookie) { config?.let { uiAddonsTarget(it, cookie) } }
    // Discovery: does the item store miss something the plugin list has? Judged only once both are read for this host.
    val inventory by store.uiAddonsInventory.collectAsStateWithLifecycle()
    val session by store.currentSessionId.collectAsStateWithLifecycle()
    val plugins = inventory?.takeIf { it.host == store.activeHostKey }
    val storeRead = addonSettings.row?.let { addonSettings.store }
    val (need, fingerprint) = remember(storeRead, plugins) {
        val need = if (storeRead != null && plugins != null) uiSyncDiscoveryNeed(storeRead, plugins.entries) else null
        need to uiSyncPluginFingerprint(plugins?.entries)
    }
    val binding = UiAddonsBinding(target, available, enabled, addonSettings.phoneItems, storeRead, need, fingerprint, session)
    LaunchedEffect(host, binding) { host.bind(binding) }
    return host
}

/**
 * The chat pane, reported to the add-on layer: where it is, what covers it, its chrome, its scheme
 * and its session. The layer draws over it; nothing here changes how the chat itself lays out.
 * Outside an add-on layer ([LocalUiAddonsHost] null) this is just [content].
 */
@Composable
internal fun UiAddonsChat(covered: Boolean, content: @Composable () -> Unit) {
    val host = LocalUiAddonsHost.current
    if (host == null) {
        content()
        return
    }
    val store = LocalSessionStore.current
    val session by store.currentSessionId.collectAsStateWithLifecycle()
    val dark = isDsDark(LocalThemeCustomization.current)
    // The app's layout direction, which follows the in-app locale (the activity handles locale and
    // layout direction changes itself, so a switch recomposes this instead of recreating the layer).
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val chrome = remember { UiAddonsChrome() }
    // Back on the chat (from Settings, from the background): what the host's item store says may
    // have changed meanwhile, so read it again. Only where the companion is there to ask.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(store, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (store.uiAddonsAvailable.value == true) store.refreshUiAddons()
        }
    }
    val pane = remember { mutableStateOf<Rect?>(null) }
    val now by rememberUpdatedState(ChatNow(covered, dark, session, rtl))

    // Read through a snapshot flow, not in composition: the chat does not recompose when the
    // keyboard moves its composer, and the layer hears each change once.
    LaunchedEffect(host) {
        try {
            snapshotFlow {
                val bounds = pane.value ?: return@snapshotFlow null
                val (isCovered, isDark, sessionId, isRtl) = now
                val composer = chrome.composer
                val tabArea = chrome.tabArea
                UiAddonsPresence(
                    left = bounds.left.roundToInt(),
                    top = bounds.top.roundToInt(),
                    width = bounds.width.roundToInt(),
                    height = bounds.height.roundToInt(),
                    chrome = UiAddonsChromeBounds(
                        paneLeft = bounds.left,
                        paneTop = bounds.top,
                        paneRight = bounds.right,
                        paneBottom = bounds.bottom,
                        contentTop = chrome.contentTop,
                        composerLeft = composer?.left,
                        composerTop = composer?.top,
                        composerRight = composer?.right,
                        transcriptBottom = tabArea?.bottom,
                    ),
                    covered = isCovered,
                    dark = isDark,
                    sessionId = sessionId,
                    rtl = isRtl,
                )
            }.collect { host.present(it) }
        } finally {
            host.present(null)
        }
    }

    // Room at the transcript's ends for the add-ons over them. Settled first: a pet being dragged
    // reports a new rectangle on every move, and the transcript should move once, where it is put
    // down. While a plugin dialog is open the room stays as it was (no room is made for a dialog).
    LaunchedEffect(host) {
        combine(host.overlay, snapshotFlow { pane.value to chrome.tabArea }) { overlay, (bounds, area) ->
            Triple(overlay, bounds, area)
        }.collectLatest { (overlay, bounds, area) ->
            if (overlay == null || bounds == null || area == null) {
                chrome.room = UiAddonsRoom.None
                return@collectLatest
            }
            if (overlay.dialogOpen) return@collectLatest
            delay(UI_ADDONS_ROOM_SETTLE_MS)
            val rects = overlay.rects.map { r ->
                floatArrayOf(r[0] + bounds.left, r[1] + bounds.top, r[2] + bounds.left, r[3] + bounds.top)
            }
            chrome.room = uiAddonsRoom(rects, area.left, area.top, area.right, area.bottom)
        }
    }

    CompositionLocalProvider(LocalUiAddonsChrome provides chrome) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { pane.value = it.boundsInRoot() }) { content() }
    }
    UiAddonsHoldMenu(host)
}

/**
 * The app's hold menu for an add-on: a finger held still on one (see [UiAddonsWebView]) opens the
 * same sheet a hold opens anywhere else in the chat, naming the item. It is the way to get an add-on
 * off something the reader needs underneath: hide add-ons in this chat (remembered, and undone from
 * the chat's Details), or open the Add-ons page to change where each one shows.
 */
@Composable
private fun UiAddonsHoldMenu(host: UiAddonsHost) {
    val hold by host.hold.collectAsStateWithLifecycle()
    var settingsOpen by remember { mutableStateOf(false) }
    val haptics = rememberDsHaptics()
    LaunchedEffect(hold) { if (hold != null) haptics.longPress() }
    hold?.let { held ->
        HoldMenu(
            onDismiss = { host.dismissHold() },
            preview = held.title,
            actions = listOfNotNull(
                held.sessionId?.let {
                    HoldAction(
                        label = stringResource(R.string.ua_hold_hide),
                        icon = Icons.Outlined.VisibilityOff,
                        detail = stringResource(R.string.ua_hold_hide_detail),
                        onClick = { host.hideFor(held) },
                    )
                },
                HoldAction(
                    label = stringResource(R.string.ua_hold_settings),
                    icon = Icons.Outlined.Settings,
                    onClick = { settingsOpen = true },
                ),
            ),
        )
    }
    if (settingsOpen) {
        val settings by rememberHostsStore().settings.collectAsStateWithLifecycle(initialValue = AppSettings())
        UiAddonsScreen(settings, onClose = { settingsOpen = false })
    }
}

/** How long the add-ons' rectangles hold still before the transcript makes room for them. */
private const val UI_ADDONS_ROOM_SETTLE_MS = 300L

/** What the chat reads in composition and the layer's snapshot flow reads back out of it. */
private data class ChatNow(val covered: Boolean, val dark: Boolean, val sessionId: String?, val rtl: Boolean)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
