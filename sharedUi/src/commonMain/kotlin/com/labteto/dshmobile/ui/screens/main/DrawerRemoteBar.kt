package com.labteto.dshmobile.ui.screens.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.shared.resources.Res
import com.labteto.dshmobile.shared.resources.common_connected
import com.labteto.dshmobile.shared.resources.common_loading
import com.labteto.dshmobile.shared.resources.common_offline
import com.labteto.dshmobile.shared.resources.common_reconnecting
import com.labteto.dshmobile.shared.resources.connect_auto_relay
import com.labteto.dshmobile.shared.resources.connect_mode_lan
import com.labteto.dshmobile.shared.resources.connect_mode_loopback
import com.labteto.dshmobile.shared.resources.connect_mode_relay
import com.labteto.dshmobile.shared.resources.connect_relay_encrypted
import com.labteto.dshmobile.shared.resources.connect_relay_plaintext
import com.labteto.dshmobile.shared.resources.remote_copy_address
import com.labteto.dshmobile.shared.resources.remote_open_controls
import com.labteto.dshmobile.shared.resources.remote_reconnect
import com.labteto.dshmobile.shared.resources.settings_connection_disconnect
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsIconButton
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.StateDot
import com.labteto.dshmobile.ui.components.StateDotState
import com.labteto.dshmobile.ui.components.clickable
import com.labteto.dshmobile.ui.components.rememberCopier
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSizes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import org.jetbrains.compose.resources.stringResource

/**
 * User-configurable layout and behaviour of the sidebar's pinned remote controls.
 *
 * Kept per device in `HostsStore` on Android and `NSUserDefaults` on iOS, and editable directly
 * inside the Remote Control sheet as well as in App Settings.
 */
@Immutable
data class RemoteBarPrefs(
    /** Keep the quick remote bar (Disconnect, Reconnect, address) pinned at the top of the sidebar. */
    val showInSidebar: Boolean = true,
    /** Use the compact single-row bar to give the session list extra vertical height. */
    val compact: Boolean = false,
    /** Ask before disconnecting; off enables instant one-tap disconnect. */
    val confirmDisconnect: Boolean = true,
)

/** Coarse transport category for the connected or remembered harness. */
enum class RemoteMode { Local, Lan, Relay }

/** Classify [host] into its transport mode so icons and labels never rely on colour alone. */
fun remoteModeOf(host: HostConfig?): RemoteMode = when {
    host == null -> RemoteMode.Lan
    host.isRelay -> RemoteMode.Relay
    host.isLoopback -> RemoteMode.Local
    else -> RemoteMode.Lan
}

/**
 * Whether the pinned sidebar remote bar should render in its single-row compact form.
 *
 * A short (landscape or large-text) drawer always uses the compact strip so the session list keeps
 * its vertical space even when the user chose the expanded bar for portrait mode.
 */
fun effectiveRemoteBarCompact(prefs: RemoteBarPrefs, shortDrawer: Boolean): Boolean =
    shortDrawer || prefs.compact

/** Layout steps for a remote bar's action row so labels never clip in any locale or text size. */
enum class RemoteActionRowLayout {
    /** Disconnect + labelled Reconnect + optional Copy icon on one row. */
    Full,
    /** Disconnect + icon Reconnect + optional Copy icon on one row. */
    IconReconnect,
    /** Disconnect full-width on top, secondary actions neatly on a second row below. */
    Stacked,
}

/**
 * Pick the roomiest layout for [rowWidth] that never clips [disconnectWidth] (or [reconnectWidth]
 * when [hasReconnect]).
 */
fun chooseRemoteActionRowLayout(
    rowWidth: Dp,
    disconnectWidth: Dp,
    reconnectWidth: Dp,
    hasReconnect: Boolean,
    hasCopy: Boolean = true,
    gap: Dp = DsSpacing.small,
    iconWidth: Dp = DsSizes.touchTarget,
): RemoteActionRowLayout {
    val copyRoom = if (hasCopy) gap + iconWidth else 0.dp
    val fullWidth = if (hasReconnect) {
        disconnectWidth + gap + reconnectWidth + copyRoom
    } else {
        disconnectWidth + copyRoom
    }
    if (fullWidth <= rowWidth) return RemoteActionRowLayout.Full
    val iconReconnectWidth = if (hasReconnect) {
        disconnectWidth + gap + iconWidth + copyRoom
    } else {
        disconnectWidth + copyRoom
    }
    if (iconReconnectWidth <= rowWidth) return RemoteActionRowLayout.IconReconnect
    return RemoteActionRowLayout.Stacked
}

/**
 * Whether a compact remote bar at [rowWidth] has enough horizontal room to spell out [disconnectWidth]
 * beside the mode/host summary and optional Reconnect icon without crushing the host label.
 */
internal fun compactRemoteShowsDisconnectLabel(
    rowWidth: Dp,
    disconnectWidth: Dp,
    hasReconnect: Boolean,
): Boolean {
    val minHostRoom = 96.dp
    val reconnectRoom = if (hasReconnect) DsSizes.touchTarget + DsSpacing.xsmall else 0.dp
    return minHostRoom + reconnectRoom + disconnectWidth + DsSpacing.xsmall <= rowWidth
}

/**
 * Order remembered hosts for the quick switcher: active host first (if present), followed by the
 * rest sorted most-recently connected first, deduplicated by [HostConfig.baseUrl].
 */
fun orderSwitchableHosts(hosts: List<HostConfig>, activeHost: HostConfig?): List<HostConfig> {
    val seen = HashSet<String>()
    val out = ArrayList<HostConfig>(hosts.size + 1)
    if (activeHost != null && seen.add(activeHost.baseUrl)) {
        out += activeHost
    }
    hosts
        .sortedByDescending { it.lastConnectedAt }
        .forEach { host ->
            if (seen.add(host.baseUrl)) out += host
        }
    return out
}

/** Semantic icon representing [mode]. */
fun remoteModeIcon(mode: RemoteMode): ImageVector = when (mode) {
    RemoteMode.Local -> FeatherIcons.Smartphone
    RemoteMode.Lan -> FeatherIcons.Wifi
    RemoteMode.Relay -> DsIcons.Shield
}

/** Localized short label for [mode]. */
@Composable
fun remoteModeLabel(mode: RemoteMode): String = when (mode) {
    RemoteMode.Local -> stringResource(Res.string.connect_mode_loopback)
    RemoteMode.Lan -> stringResource(Res.string.connect_mode_lan)
    RemoteMode.Relay -> stringResource(Res.string.connect_mode_relay)
}

/** Shared localized label for an encrypted (TLS) remote endpoint. */
@Composable
fun remoteEncryptedLabel(): String = stringResource(Res.string.connect_relay_encrypted)

/** Shared localized warning label for an unencrypted relay endpoint. */
@Composable
fun remotePlaintextLabel(): String = stringResource(Res.string.connect_relay_plaintext)

/** Shared localized label for the paired-relay Wi-Fi auto-connect switch. */
@Composable
fun remoteAutoRelayLabel(): String = stringResource(Res.string.connect_auto_relay)

/** Localized live connection status label for [phase]. */
@Composable
fun connectionPhaseLabel(phase: ConnectionPhase): String = when (phase) {
    ConnectionPhase.CONNECTED -> stringResource(Res.string.common_connected)
    ConnectionPhase.RECONNECTING -> stringResource(Res.string.common_reconnecting)
    ConnectionPhase.CONNECTING -> stringResource(Res.string.common_loading)
    ConnectionPhase.DISCONNECTED -> stringResource(Res.string.common_offline)
}

/** Status dot mapping shared by the sidebar remote bar and the Remote Control sheet. */
fun connectionPhaseDot(phase: ConnectionPhase): StateDotState = when (phase) {
    ConnectionPhase.CONNECTED -> StateDotState.Done
    ConnectionPhase.CONNECTING, ConnectionPhase.RECONNECTING -> StateDotState.Warning
    ConnectionPhase.DISCONNECTED -> StateDotState.Idle
}

/** Horizontal chrome of a Small [DsButton] with an icon: 12dp padding × 2 + 15dp icon + 8dp gap + 4dp slack. */
private val SmallIconButtonChrome = 51.dp

/**
 * Sticky remote control bar pinned directly beneath [DrawerBrandRow] in [SessionDrawer].
 *
 * Keeps the highest-priority remote action (**Disconnect**) permanently reachable at the top of
 * the sidebar while the user scrolls through sessions, alongside one-tap **Reconnect**, one-tap
 * host address copy, and direct entry into the full Remote Control sheet.
 */
@Composable
internal fun DrawerRemoteBar(
    host: HostConfig,
    phase: ConnectionPhase,
    compact: Boolean,
    onDisconnect: () -> Unit,
    onReconnect: (() -> Unit)?,
    onOpenRemote: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val copy = rememberCopier()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val mode = remoteModeOf(host)
    val address = technicalDisplay(host.displayAddress)
    val disconnectLabel = stringResource(Res.string.settings_connection_disconnect)
    val reconnectLabel = stringResource(Res.string.remote_reconnect)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.borderL2),
    ) {
        if (compact) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = DsSpacing.medium, end = DsSpacing.xsmall, top = 2.dp, bottom = 2.dp),
            ) {
                val disconnectBtnWidth = remember(disconnectLabel, density.density, density.fontScale, measurer) {
                    with(density) {
                        measurer.measure(disconnectLabel, DsType.small13Strong, softWrap = false, maxLines = 1).size.width.toDp()
                    } + SmallIconButtonChrome
                }
                val showDisconnectText = compactRemoteShowsDisconnectLabel(maxWidth, disconnectBtnWidth, onReconnect != null)
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = DsSizes.touchTarget),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = DsSizes.touchTarget)
                            .clip(DsShapes.row)
                            .then(
                                if (onOpenRemote != null) {
                                    Modifier.clickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(Res.string.remote_open_controls),
                                    ) {
                                        haptics.tap()
                                        onOpenRemote()
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(end = DsSpacing.xsmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        StateDot(connectionPhaseDot(phase), size = 7.dp)
                        Icon(
                            imageVector = remoteModeIcon(mode),
                            contentDescription = remoteModeLabel(mode),
                            tint = colors.labelSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = address,
                            style = DsType.mono12,
                            color = colors.labelSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (onReconnect != null) {
                        DsIconButton(
                            icon = FeatherIcons.RefreshCw,
                            contentDescription = reconnectLabel,
                            onClick = onReconnect,
                            tint = colors.labelSecondary,
                            iconSize = 16.dp,
                        )
                    }
                    if (showDisconnectText) {
                        DsButton(
                            text = disconnectLabel,
                            onClick = onDisconnect,
                            variant = DsButtonVariant.Danger,
                            size = DsButtonSize.Small,
                            icon = FeatherIcons.Power,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    } else {
                        DsIconButton(
                            icon = FeatherIcons.Power,
                            contentDescription = disconnectLabel,
                            onClick = onDisconnect,
                            tint = colors.error,
                            iconSize = 18.dp,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = DsSpacing.medium, end = DsSpacing.medium, top = DsSpacing.small, bottom = DsSpacing.small),
                verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 36.dp)
                        .clip(DsShapes.row)
                        .then(
                            if (onOpenRemote != null) {
                                Modifier.clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(Res.string.remote_open_controls),
                                ) {
                                    haptics.tap()
                                    onOpenRemote()
                                }
                            } else {
                                Modifier
                            },
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    RemoteModeBadge(mode = mode, encrypted = host.useTls)
                    Text(
                        text = address,
                        style = DsType.mono12,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onOpenRemote != null) {
                        Icon(
                            imageVector = FeatherIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.labelTertiary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val rowLayout = remember(
                        maxWidth,
                        disconnectLabel,
                        reconnectLabel,
                        onReconnect != null,
                        density.density,
                        density.fontScale,
                        measurer,
                    ) {
                        fun measureBtn(label: String): Dp = with(density) {
                            measurer.measure(label, DsType.small13Strong, softWrap = false, maxLines = 1).size.width.toDp()
                        } + SmallIconButtonChrome
                        chooseRemoteActionRowLayout(
                            rowWidth = maxWidth,
                            disconnectWidth = measureBtn(disconnectLabel),
                            reconnectWidth = measureBtn(reconnectLabel),
                            hasReconnect = onReconnect != null,
                        )
                    }
                    when (rowLayout) {
                        RemoteActionRowLayout.Full -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                        ) {
                            DsButton(
                                text = disconnectLabel,
                                onClick = onDisconnect,
                                variant = DsButtonVariant.Danger,
                                size = DsButtonSize.Small,
                                icon = FeatherIcons.Power,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            )
                            if (onReconnect != null) {
                                DsButton(
                                    text = reconnectLabel,
                                    onClick = onReconnect,
                                    variant = DsButtonVariant.Outline,
                                    size = DsButtonSize.Small,
                                    icon = FeatherIcons.RefreshCw,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                            DsIconButton(
                                icon = DsIcons.ContentCopy,
                                contentDescription = stringResource(Res.string.remote_copy_address),
                                onClick = { copy(host.displayAddress) },
                                tint = colors.labelSecondary,
                                iconSize = 17.dp,
                            )
                        }
                        RemoteActionRowLayout.IconReconnect -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                        ) {
                            DsButton(
                                text = disconnectLabel,
                                onClick = onDisconnect,
                                variant = DsButtonVariant.Danger,
                                size = DsButtonSize.Small,
                                icon = FeatherIcons.Power,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            )
                            if (onReconnect != null) {
                                DsIconButton(
                                    icon = FeatherIcons.RefreshCw,
                                    contentDescription = reconnectLabel,
                                    onClick = onReconnect,
                                    tint = colors.labelSecondary,
                                    iconSize = 17.dp,
                                )
                            }
                            DsIconButton(
                                icon = DsIcons.ContentCopy,
                                contentDescription = stringResource(Res.string.remote_copy_address),
                                onClick = { copy(host.displayAddress) },
                                tint = colors.labelSecondary,
                                iconSize = 17.dp,
                            )
                        }
                        RemoteActionRowLayout.Stacked -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                        ) {
                            DsButton(
                                text = disconnectLabel,
                                onClick = onDisconnect,
                                variant = DsButtonVariant.Danger,
                                size = DsButtonSize.Small,
                                icon = FeatherIcons.Power,
                                allowWrap = true,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                            ) {
                                if (onReconnect != null) {
                                    DsButton(
                                        text = reconnectLabel,
                                        onClick = onReconnect,
                                        variant = DsButtonVariant.Outline,
                                        size = DsButtonSize.Small,
                                        icon = FeatherIcons.RefreshCw,
                                        allowWrap = true,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    )
                                }
                                DsIconButton(
                                    icon = DsIcons.ContentCopy,
                                    contentDescription = stringResource(Res.string.remote_copy_address),
                                    onClick = { copy(host.displayAddress) },
                                    tint = colors.labelSecondary,
                                    iconSize = 17.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Compact non-interactive badge pairing transport icon + label (+ lock cue for TLS). */
@Composable
fun RemoteModeBadge(
    mode: RemoteMode,
    encrypted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = DsTheme.colors
    val accent = mode == RemoteMode.Relay || encrypted
    Row(
        modifier = modifier
            .height(DsSizes.tag)
            .clip(DsShapes.chip)
            .background(if (accent) colors.accentTertiary else colors.bgLayer3)
            .padding(horizontal = DsSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = remoteModeIcon(mode),
            contentDescription = null,
            tint = if (accent) colors.accent else colors.labelSecondary,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = remoteModeLabel(mode),
            style = DsType.xsmall12,
            color = if (accent) colors.accent else colors.labelSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (encrypted && mode != RemoteMode.Relay) {
            Text(
                text = "·",
                style = DsType.xsmall12,
                color = colors.accent,
            )
            Text(
                text = stringResource(Res.string.connect_relay_encrypted),
                style = DsType.xsmall12,
                color = colors.accent,
                maxLines = 1,
            )
        }
    }
}
