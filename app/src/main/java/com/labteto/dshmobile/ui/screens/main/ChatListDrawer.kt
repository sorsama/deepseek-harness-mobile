package com.labteto.dshmobile.ui.screens.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.labteto.dshmobile.R
import com.labteto.dshmobile.connection.HostsStore
import com.labteto.dshmobile.distribution.rememberDrawerProjects
import com.labteto.dshmobile.ui.rememberHostsStore
import com.labteto.dshmobile.ui.screens.harnesssettings.HarnessSettingsScreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The sessions drawer, as Android hosts it.
 *
 * [SessionDrawer] is the drawer itself and reads nothing that is Android's. This host gives it what
 * only Android has: the phone-side preferences in [HostsStore], the calendar from `java.time`, the
 * TalkBack announcement through the view, the reorganized Remote Control sheet ([DrawerRemoteSheet]),
 * and, in the GitHub distribution, the built-in harness's projects (start, clone, import, export),
 * whose job dialog and page `rememberDrawerProjects` shows.
 */
@Composable
fun ChatListDrawer(
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAutomations: () -> Unit = {},
    pinControl: (@Composable () -> Unit)? = null,
) {
    val hostsStore = rememberHostsStore()
    val prefs = remember(hostsStore) { HostsStoreDrawerPrefs(hostsStore) }
    val remoteVm: RemoteControlViewModel = hiltViewModel()
    val dialogs = remember { SessionDrawerDialogs() }
    var remoteSheetOpen by rememberSaveable { mutableStateOf(false) }
    var harnessSettingsOpen by rememberSaveable { mutableStateOf(false) }
    // The built-in harness's projects (the GitHub distribution only; null on Google Play).
    val projects = rememberDrawerProjects(dialogs, onClose)
    // Where a moved row landed, said to TalkBack through the view.
    val view = LocalView.current
    val moveAnnounceFormat = stringResource(R.string.chatlist_move_announce)

    SessionDrawer(
        prefs = prefs,
        calendar = JavaTimeDrawerCalendar,
        dialogs = dialogs,
        onClose = onClose,
        onOpenSettings = onOpenSettings,
        onOpenAutomations = onOpenAutomations,
        pinControl = pinControl,
        announceMove = { position, size ->
            view.announceForAccessibility(String.format(moveAnnounceFormat, position, size))
        },
        projects = projects,
        onDisconnect = remoteVm::disconnect,
        onOpenRemote = { remoteSheetOpen = true },
        onReconnect = remoteVm::reconnect,
    )

    if (remoteSheetOpen) {
        DrawerRemoteSheet(
            viewModel = remoteVm,
            onDismiss = { remoteSheetOpen = false },
            onOpenSettings = onOpenSettings,
            onOpenHarnessSettings = { harnessSettingsOpen = true },
        )
    }

    if (harnessSettingsOpen) {
        HarnessSettingsScreen(onClose = { harnessSettingsOpen = false })
    }
}

/** [HostsStore] is where Android keeps the drawer's phone-side preferences. */
private class HostsStoreDrawerPrefs(private val hosts: HostsStore) : SessionDrawerPrefs {
    override val sessionSort: Flow<String> get() = hosts.sessionSort

    override suspend fun setSessionSort(value: String) {
        hosts.setSessionSort(value)
    }

    override fun ungroupedOrder(hostKey: String?): Flow<List<String>> = hosts.ungroupedOrder(hostKey)

    override suspend fun setUngroupedOrder(hostKey: String, ids: List<String>) {
        hosts.setUngroupedOrder(hostKey, ids)
    }

    override fun collapsedProjects(hostKey: String?): Flow<Set<String>> = hosts.collapsedProjects(hostKey)

    override suspend fun setProjectCollapsed(hostKey: String, projectKey: String, collapsed: Boolean) {
        hosts.setProjectCollapsed(hostKey, projectKey, collapsed)
    }

    override val remoteBarPrefs: Flow<RemoteBarPrefs>
        get() = hosts.settings
            .map { RemoteBarPrefs(it.remoteBarInSidebar, it.remoteBarCompact, it.confirmDisconnect) }
            .distinctUntilChanged()

    override suspend fun setRemoteBarInSidebar(enabled: Boolean) {
        hosts.setSetting { it.copy(remoteBarInSidebar = enabled) }
    }

    override suspend fun setRemoteBarCompact(compact: Boolean) {
        hosts.setSetting { it.copy(remoteBarCompact = compact) }
    }

    override suspend fun setConfirmDisconnect(confirm: Boolean) {
        hosts.setSetting { it.copy(confirmDisconnect = confirm) }
    }
}

// ---------------------------------------------------------------------------
// The calendar of the date headings
// ---------------------------------------------------------------------------

private val dayFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Days are `java.time` epoch days in the device's zone. */
private object JavaTimeDrawerCalendar : DrawerCalendar {
    override fun dayOf(epochMs: Long): Long =
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    @Composable
    override fun label(day: Long): String = dayLabel(LocalDate.ofEpochDay(day))
}

@Composable
private fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> stringResource(R.string.ink_chat_today)
        today.minusDays(1) -> stringResource(R.string.ink_chat_yesterday)
        else -> dayFormatter.format(day)
    }
}
