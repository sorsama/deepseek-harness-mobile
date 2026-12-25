package com.labteto.dshmobile.ui.screens.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.core.DshCore
import com.labteto.dshmobile.distribution.remoteLocalHarnessSection
import com.labteto.dshmobile.models.AccountStatus
import com.labteto.dshmobile.models.ModelReadiness
import com.labteto.dshmobile.models.available
import com.labteto.dshmobile.models.canSignIn
import com.labteto.dshmobile.termux.HarnessControl
import com.labteto.dshmobile.termux.TermuxPaths
import com.labteto.dshmobile.ui.LocalSessionStore
import com.labteto.dshmobile.ui.components.DsBottomSheet
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsCard
import com.labteto.dshmobile.ui.components.DsDialog
import com.labteto.dshmobile.ui.components.DsIconButton
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.DsPill
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.LocalDsSheetHide
import com.labteto.dshmobile.ui.components.SectionHeader
import com.labteto.dshmobile.ui.components.StateDot
import com.labteto.dshmobile.ui.components.ToggleRow
import com.labteto.dshmobile.ui.components.clickable
import com.labteto.dshmobile.ui.components.rememberCopier
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.screens.connect.LoopbackStatus
import com.labteto.dshmobile.ui.screens.connect.harnessFailureCommand
import com.labteto.dshmobile.ui.screens.connect.harnessFailureMessage
import com.labteto.dshmobile.ui.screens.connect.loopbackStatusText
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType

/**
 * Reorganized Remote Control sheet opened from the sidebar's host pill (`[• host v]`) or pinned
 * remote bar.
 *
 * Layout is ordered strictly by user priority:
 *  1. **Sticky top bar** (never scrolls away): live connection state, transport mode badge, host
 *     address, and immediate **Disconnect**, **Reconnect**, and **Copy address** buttons.
 *  2. **Shortcuts**: Models & API keys (with readiness), Harness settings, and App settings.
 *  3. **Switch harness**: one-tap switch between remembered Local / LAN / Relay harnesses.
 *  4. **Local harness**: quick Start / Stop / Restart controls for Built-in or Termux harness.
 *  5. **Sidebar controls**: live toggles for pinning the bar, compact mode, and disconnect prompt.
 *  6. **Connection and background**: live keep-alive and auto-connect switches.
 *  7. **Host details**: home directory and protocol baseline at the foot.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DrawerRemoteSheet(
    viewModel: RemoteControlViewModel,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHarnessSettings: () -> Unit,
) {
    val store = LocalSessionStore.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val connection by viewModel.connectionState.collectAsStateWithLifecycle()
    val readiness by viewModel.modelReadiness.collectAsStateWithLifecycle()
    val accountStatus by viewModel.accountStatus.collectAsStateWithLifecycle()
    val canSignInOnPhone by viewModel.canSignInOnPhone.collectAsStateWithLifecycle()
    val harnessSettingsAvailable by store.harnessSettingsAvailable.collectAsStateWithLifecycle()
    val accountAvailable by store.accountAvailable.collectAsStateWithLifecycle()
    val hostInfo by store.hostInfo.collectAsStateWithLifecycle()
    val loopbackPort by viewModel.loopbackPort.collectAsStateWithLifecycle()

    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val copy = rememberCopier()
    var showDisconnectDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshModelReadiness()
        if (viewModel.termuxInstalled) viewModel.refreshLoopback()
    }

    val host = connection.host
    val mode = remoteModeOf(host)
    val connected = connection.phase == ConnectionPhase.CONNECTED || connection.phase == ConnectionPhase.RECONNECTING
    val switchableHosts = remember(hosts, host) { orderSwitchableHosts(hosts, host) }
    val hasRelayHost = remember(hosts, host) { host?.isRelay == true || hosts.any { it.isRelay } }

    DsBottomSheet(
        title = stringResource(R.string.remote_panel_title),
        subtitle = host?.let { it.name.takeIf(String::isNotBlank) ?: it.displayAddress },
        onDismiss = onDismiss,
    ) {
        val hideSheet = LocalDsSheetHide.current
        val requestDisconnect: () -> Unit = {
            if (settings.confirmDisconnect) {
                showDisconnectDialog = true
            } else {
                hideSheet {
                    onDismiss()
                    viewModel.disconnect()
                }
            }
        }

        // ---- 1. STICKY TOP ZONE (always stays on top while content below scrolls) -------------
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
            ) {
                StateDot(connectionPhaseDot(connection.phase), size = 8.dp)
                Text(
                    text = connectionPhaseLabel(connection.phase),
                    style = DsType.std14Strong,
                    color = colors.labelPrimary,
                )
                if (host != null) {
                    RemoteModeBadge(mode = mode, encrypted = host.useTls)
                }
                Spacer(Modifier.weight(1f))
                if (host != null && host.isRelay && host.isPlaintext) {
                    DsPill(text = remotePlaintextLabel(), warn = true)
                }
            }

            if (host != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DsShapes.row)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.remote_copy_address),
                        ) { copy(host.displayAddress) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    Text(
                        text = technicalDisplay(host.displayAddress),
                        style = DsType.mono13,
                        color = colors.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = DsIcons.ContentCopy,
                        contentDescription = stringResource(R.string.remote_copy_address),
                        tint = colors.labelTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Primary sticky actions: Disconnect leads on the left and never scrolls off screen.
            // Copy lives on the address row directly above so the action bar stays focused and
            // gives both Disconnect and Reconnect room for full labels.
            val disconnectLabel = stringResource(R.string.settings_connection_disconnect)
            val reconnectLabel = stringResource(R.string.remote_reconnect)
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val actionLayout = remember(
                    maxWidth,
                    disconnectLabel,
                    reconnectLabel,
                    density.density,
                    density.fontScale,
                    measurer,
                ) {
                    // Normal DsButton horizontal chrome: 16dp * 2 + 18dp icon + 8dp gap + 4dp slack.
                    val chrome = 62.dp
                    fun widthOf(text: String): Dp = with(density) {
                        measurer.measure(text, DsType.button, softWrap = false, maxLines = 1).size.width.toDp()
                    } + chrome
                    chooseRemoteActionRowLayout(
                        rowWidth = maxWidth,
                        disconnectWidth = widthOf(disconnectLabel),
                        reconnectWidth = widthOf(reconnectLabel),
                        hasReconnect = true,
                        hasCopy = false,
                    )
                }
                when (actionLayout) {
                    RemoteActionRowLayout.Full -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        DsButton(
                            text = disconnectLabel,
                            onClick = requestDisconnect,
                            enabled = connected || host != null,
                            variant = DsButtonVariant.Danger,
                            size = DsButtonSize.Normal,
                            icon = FeatherIcons.Power,
                            modifier = Modifier.weight(1f),
                        )
                        DsButton(
                            text = reconnectLabel,
                            onClick = {
                                haptics.confirm()
                                viewModel.reconnect()
                            },
                            enabled = host != null,
                            variant = DsButtonVariant.Outline,
                            size = DsButtonSize.Normal,
                            icon = FeatherIcons.RefreshCw,
                        )
                    }
                    RemoteActionRowLayout.IconReconnect -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        DsButton(
                            text = disconnectLabel,
                            onClick = requestDisconnect,
                            enabled = connected || host != null,
                            variant = DsButtonVariant.Danger,
                            size = DsButtonSize.Normal,
                            icon = FeatherIcons.Power,
                            modifier = Modifier.weight(1f),
                        )
                        DsIconButton(
                            icon = FeatherIcons.RefreshCw,
                            contentDescription = reconnectLabel,
                            onClick = {
                                haptics.confirm()
                                viewModel.reconnect()
                            },
                            enabled = host != null,
                            tint = colors.labelSecondary,
                            iconSize = 18.dp,
                            bordered = true,
                        )
                    }
                    RemoteActionRowLayout.Stacked -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        DsButton(
                            text = disconnectLabel,
                            onClick = requestDisconnect,
                            enabled = connected || host != null,
                            variant = DsButtonVariant.Danger,
                            size = DsButtonSize.Normal,
                            icon = FeatherIcons.Power,
                            allowWrap = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DsButton(
                            text = reconnectLabel,
                            onClick = {
                                haptics.confirm()
                                viewModel.reconnect()
                            },
                            enabled = host != null,
                            variant = DsButtonVariant.Outline,
                            size = DsButtonSize.Normal,
                            icon = FeatherIcons.RefreshCw,
                            allowWrap = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = colors.borderL1,
            modifier = Modifier.padding(top = DsSpacing.xsmall),
        )

        // ---- 2. SCROLLABLE BODY (ordered from highest-frequency to diagnostics) ---------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.comfortable),
        ) {
            Spacer(Modifier.height(DsSpacing.tiny))

            // Shortcuts: Models & API keys, Harness settings, App settings.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                SectionHeader(stringResource(R.string.remote_section_shortcuts))
                RemoteCardGroup {
                    if (connection.phase == ConnectionPhase.CONNECTED) {
                        val readinessSubtitle = when (readiness) {
                            ModelReadiness.Ready -> stringResource(R.string.models_status_ready)
                            ModelReadiness.NoneUsable -> stringResource(R.string.models_settings_none)
                            ModelReadiness.Unknown -> null
                        }
                        val readinessColor = when (readiness) {
                            ModelReadiness.Ready -> colors.success
                            ModelReadiness.NoneUsable -> colors.warnLabel
                            ModelReadiness.Unknown -> colors.labelTertiary
                        }
                        RemoteActionRow(
                            icon = FeatherIcons.Cpu,
                            title = stringResource(R.string.models_keys_title),
                            subtitle = readinessSubtitle,
                            subtitleColor = readinessColor,
                            onClick = {
                                hideSheet {
                                    onDismiss()
                                    viewModel.openModels()
                                }
                            },
                        )
                        if (accountStatus.available) {
                            HorizontalDivider(color = colors.borderL1)
                            val showSignInTitle = canSignInOnPhone && accountStatus.canSignIn
                            RemoteActionRow(
                                icon = Icons.Outlined.Person,
                                title = stringResource(if (showSignInTitle) R.string.acct_sign_in_deepseek else R.string.acct_title),
                                subtitle = when (accountStatus) {
                                    AccountStatus.SignedIn -> stringResource(R.string.acct_signed_in)
                                    AccountStatus.SigningIn -> stringResource(R.string.acct_progress_title)
                                    else -> stringResource(R.string.acct_summary)
                                },
                                subtitleColor = when (accountStatus) {
                                    AccountStatus.SignedIn -> colors.success
                                    AccountStatus.SigningIn -> colors.accent
                                    else -> colors.labelTertiary
                                },
                                onClick = {
                                    hideSheet {
                                        onDismiss()
                                        viewModel.openAccount(autoStart = canSignInOnPhone && accountStatus == AccountStatus.SignedOut)
                                    }
                                },
                            )
                        }
                        if (harnessSettingsAvailable != false || accountAvailable != false) {
                            HorizontalDivider(color = colors.borderL1)
                            RemoteActionRow(
                                icon = FeatherIcons.Sliders,
                                title = stringResource(R.string.hs_title),
                                subtitle = stringResource(R.string.hs_entry_summary),
                                onClick = {
                                    hideSheet {
                                        onDismiss()
                                        onOpenHarnessSettings()
                                    }
                                },
                            )
                        }
                        HorizontalDivider(color = colors.borderL1)
                    }
                    RemoteActionRow(
                        icon = DsIcons.SettingsOutlined,
                        title = stringResource(R.string.remote_app_settings),
                        onClick = {
                            hideSheet {
                                onDismiss()
                                onOpenSettings()
                            }
                        },
                    )
                }
            }

            // Quick host switcher: one-tap jump between remembered harnesses.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                SectionHeader(stringResource(R.string.remote_section_switch_host))
                RemoteCardGroup {
                    val others = switchableHosts.filter { it.baseUrl != host?.baseUrl }
                    if (others.isEmpty()) {
                        Text(
                            text = stringResource(R.string.remote_switch_host_empty),
                            style = DsType.small13,
                            color = colors.labelTertiary,
                            modifier = Modifier.padding(vertical = DsSpacing.small),
                        )
                    } else {
                        switchableHosts.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(color = colors.borderL1)
                            val isActive = item.baseUrl == host?.baseUrl
                            HostSwitchRow(
                                host = item,
                                isActive = isActive,
                                onSelect = {
                                    haptics.confirm()
                                    hideSheet {
                                        onDismiss()
                                        viewModel.switchHost(item)
                                    }
                                },
                            )
                        }
                    }
                    HorizontalDivider(color = colors.borderL1)
                    RemoteActionRow(
                        icon = FeatherIcons.Server,
                        title = stringResource(R.string.remote_switch_another),
                        onClick = requestDisconnect,
                    )
                }
            }

            // Local harness controls (Built-in on GitHub distribution, and/or Termux).
            val builtInShown = remoteLocalHarnessSection(
                settings = settings,
                port = loopbackPort,
                onLeaveLoopback = viewModel::leaveLoopback,
                onSetAutoStart = { on -> viewModel.set { it.copy(autoStartBuiltInHarness = on) } },
            )
            if (viewModel.termuxInstalled) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                    if (!builtInShown) {
                        SectionHeader(stringResource(R.string.connect_loopback_title))
                    }
                    RemoteTermuxCard(
                        viewModel = viewModel,
                        title = stringResource(if (builtInShown) R.string.runtime_termux_heading else R.string.settings_termux),
                    )
                }
            }

            // Sidebar controls: user-changeable preferences right in context.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                SectionHeader(stringResource(R.string.remote_section_sidebar_prefs))
                RemoteCardGroup {
                    ToggleRow(
                        label = stringResource(R.string.remote_pref_pin_bar),
                        checked = settings.remoteBarInSidebar,
                        hint = stringResource(R.string.remote_pref_pin_bar_hint),
                        onChange = { viewModel.set { it.copy(remoteBarInSidebar = !it.remoteBarInSidebar) } },
                    )
                    HorizontalDivider(color = colors.borderL1)
                    ToggleRow(
                        label = stringResource(R.string.remote_pref_compact_bar),
                        checked = settings.remoteBarCompact,
                        hint = stringResource(R.string.remote_pref_compact_bar_hint),
                        enabled = settings.remoteBarInSidebar,
                        onChange = { viewModel.set { it.copy(remoteBarCompact = !it.remoteBarCompact) } },
                    )
                    HorizontalDivider(color = colors.borderL1)
                    ToggleRow(
                        label = stringResource(R.string.remote_pref_confirm_disconnect),
                        checked = settings.confirmDisconnect,
                        hint = stringResource(R.string.remote_pref_confirm_disconnect_hint),
                        onChange = { viewModel.set { it.copy(confirmDisconnect = !it.confirmDisconnect) } },
                    )
                }
            }

            // Connection & background behavior.
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                SectionHeader(stringResource(R.string.remote_section_connection_prefs))
                RemoteCardGroup {
                    ToggleRow(
                        label = stringResource(R.string.settings_background),
                        checked = settings.keepConnectedInBackground,
                        hint = stringResource(R.string.settings_background_hint),
                        onChange = { viewModel.set { it.copy(keepConnectedInBackground = !it.keepConnectedInBackground) } },
                    )
                    HorizontalDivider(color = colors.borderL1)
                    ToggleRow(
                        label = stringResource(R.string.connect_auto_last),
                        checked = settings.autoConnectLast,
                        onChange = { viewModel.set { it.copy(autoConnectLast = !it.autoConnectLast) } },
                    )
                    HorizontalDivider(color = colors.borderL1)
                    ToggleRow(
                        label = stringResource(R.string.connect_auto_lan),
                        checked = settings.autoConnectLan,
                        onChange = { viewModel.set { it.copy(autoConnectLan = !it.autoConnectLan) } },
                    )
                    HorizontalDivider(color = colors.borderL1)
                    ToggleRow(
                        label = stringResource(R.string.connect_auto_loopback),
                        checked = settings.autoConnectLoopback,
                        onChange = { viewModel.set { it.copy(autoConnectLoopback = !it.autoConnectLoopback) } },
                    )
                    if (hasRelayHost) {
                        HorizontalDivider(color = colors.borderL1)
                        ToggleRow(
                            label = remoteAutoRelayLabel(),
                            checked = settings.autoConnectRelay,
                            onChange = { viewModel.set { it.copy(autoConnectRelay = !it.autoConnectRelay) } },
                        )
                    }
                }
            }

            // Host diagnostic details at the bottom (low-frequency info).
            if (host != null) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                    SectionHeader(stringResource(R.string.remote_section_host_details))
                    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall)) {
                        Text(
                            text = technicalDisplay(host.baseUrl),
                            style = DsType.mono12,
                            color = colors.labelSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val home = hostInfo?.home ?: host.lastHome
                        if (!home.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.connect_harness_home, technicalDisplay(home)),
                                style = DsType.mono12,
                                color = colors.labelTertiary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = stringResource(R.string.connect_protocol_baseline, DshCore.PROTOCOL_BASELINE),
                            style = DsType.caption11,
                            color = colors.labelCaption,
                        )
                    }
                }
            }

            Spacer(Modifier.height(DsSpacing.small))
        }
    }

    if (showDisconnectDialog) {
        DsDialog(
            title = stringResource(R.string.settings_connection_disconnect_confirm),
            onDismiss = { showDisconnectDialog = false },
        ) {
            Text(
                stringResource(R.string.settings_connection_disconnect_message),
                style = DsType.std14,
                color = colors.labelSecondary,
                modifier = Modifier.padding(bottom = DsSpacing.medium),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
                DsButton(
                    text = stringResource(R.string.settings_connection_disconnect),
                    onClick = {
                        showDisconnectDialog = false
                        onDismiss()
                        viewModel.disconnect()
                    },
                    variant = DsButtonVariant.Danger,
                )
                DsButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { showDisconnectDialog = false },
                    variant = DsButtonVariant.Ghost,
                )
            }
        }
    }
}

@Composable
private fun RemoteCardGroup(content: @Composable ColumnScope.() -> Unit) {
    val colors = DsTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DsShapes.block)
            .background(colors.bgLayer1)
            .border(BorderStroke(1.dp, colors.borderL2), DsShapes.block)
            .padding(horizontal = DsSpacing.medium),
        content = content,
    )
}

@Composable
private fun RemoteActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    subtitleColor: Color = DsTheme.colors.labelTertiary,
    onClick: () -> Unit,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(DsShapes.row)
            .clickable(role = Role.Button) {
                haptics.tap()
                onClick()
            }
            .padding(vertical = DsSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.labelSecondary,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = DsType.rowTitle,
                color = colors.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = DsType.small13,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.labelTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun HostSwitchRow(
    host: HostConfig,
    isActive: Boolean,
    onSelect: () -> Unit,
) {
    val colors = DsTheme.colors
    val mode = remoteModeOf(host)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(DsShapes.row)
            .then(
                if (!isActive) Modifier.clickable(role = Role.Button, onClick = onSelect)
                else Modifier,
            )
            .padding(vertical = DsSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
    ) {
        Icon(
            imageVector = remoteModeIcon(mode),
            contentDescription = remoteModeLabel(mode),
            tint = if (isActive) colors.accent else colors.labelSecondary,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
            ) {
                Text(
                    text = host.name.ifBlank { host.host },
                    style = DsType.rowTitle,
                    color = if (isActive) colors.labelPrimary else colors.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isActive) {
                    DsPill(text = stringResource(R.string.remote_host_current), selected = true)
                }
            }
            Text(
                text = listOfNotNull(
                    remoteModeLabel(mode),
                    technicalDisplay(host.displayAddress),
                    if (host.useTls) remoteEncryptedLabel() else null,
                ).joinToString(" · "),
                style = DsType.mono12,
                color = colors.labelTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!isActive) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.labelTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemoteTermuxCard(
    viewModel: RemoteControlViewModel,
    title: String,
) {
    val colors = DsTheme.colors
    val context = LocalContext.current
    val control by viewModel.harnessControl.collectAsStateWithLifecycle()
    val loopback by viewModel.loopback.collectAsStateWithLifecycle()
    val port by viewModel.loopbackPort.collectAsStateWithLifecycle()
    var pendingStop by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            if (pendingStop) viewModel.stopTermuxHarness() else viewModel.startTermuxHarness()
        }
    }

    DsCard(verticalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
        Text(title, style = DsType.rowTitle, color = colors.labelPrimary)
        Text(
            loopbackStatusText(loopback, control, port),
            style = DsType.small13,
            color = colors.labelTertiary,
        )
        (control as? HarnessControl.Failed)?.let { failed ->
            Text(harnessFailureMessage(failed.reason), style = DsType.caption11, color = colors.warnLabel)
            harnessFailureCommand(failed.reason)?.let { command ->
                Text(command, style = DsType.mdCode, color = colors.warnLabel)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
        ) {
            val busy = control.busy
            when (loopback) {
                is LoopbackStatus.Down -> DsButton(
                    text = stringResource(R.string.connect_loopback_start),
                    onClick = {
                        if (viewModel.hasTermuxPermission()) viewModel.startTermuxHarness()
                        else {
                            pendingStop = false
                            permissionLauncher.launch(TermuxPaths.PERMISSION)
                        }
                    },
                    enabled = !busy,
                    variant = DsButtonVariant.Outline,
                    size = DsButtonSize.Small,
                )
                LoopbackStatus.Unknown -> Unit
                else -> DsButton(
                    text = stringResource(R.string.connect_loopback_stop),
                    onClick = {
                        if (viewModel.hasTermuxPermission()) viewModel.stopTermuxHarness()
                        else {
                            pendingStop = true
                            permissionLauncher.launch(TermuxPaths.PERMISSION)
                        }
                    },
                    enabled = !busy,
                    variant = DsButtonVariant.Outline,
                    size = DsButtonSize.Small,
                )
            }
            DsButton(
                text = stringResource(R.string.connect_loopback_open_termux),
                onClick = { viewModel.openTermuxIntent()?.let { intent -> runCatching { context.startActivity(intent) } } },
                variant = DsButtonVariant.Ghost,
                size = DsButtonSize.Small,
            )
            if (control is HarnessControl.Failed) {
                DsButton(
                    text = stringResource(R.string.common_ok),
                    onClick = viewModel::acknowledgeHarnessControl,
                    variant = DsButtonVariant.Ghost,
                    size = DsButtonSize.Small,
                )
            }
        }
    }
}
