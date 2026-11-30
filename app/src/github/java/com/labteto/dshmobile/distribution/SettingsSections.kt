package com.labteto.dshmobile.distribution

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.BuildConfig
import com.labteto.dshmobile.R
import com.labteto.dshmobile.connection.AppSettings
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.ToggleRow
import com.labteto.dshmobile.ui.screens.runtime.BuiltInControlsViewModel
import com.labteto.dshmobile.ui.screens.runtime.BuiltInSettingsEntry
import com.labteto.dshmobile.ui.screens.settings.SettingsViewModel
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import com.labteto.dshmobile.ui.update.LocalUpdateUi
import com.labteto.dshmobile.ui.update.UpdatePanel
import com.labteto.dshmobile.update.UpdateChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Settings, the built-in harness's card: where it is started, stopped and set up. Returns whether
 * this phone can run the built-in harness at all, which the Termux card beside it needs to name itself.
 */
@Composable
fun BuiltInSettingsSection(viewModel: SettingsViewModel, settings: AppSettings): Boolean {
    val host = hiltViewModel<BuiltInControlsViewModel>().host
    val builtInState by host.state.collectAsStateWithLifecycle()
    val builtInPort by viewModel.loopbackPort.collectAsStateWithLifecycle()
    BuiltInSettingsEntry(
        host = host,
        port = builtInPort,
        autoStart = settings.autoStartBuiltInHarness,
        onAutoStartChange = { on -> viewModel.set { it.copy(autoStartBuiltInHarness = on) } },
        onStart = { host.start(builtInPort) },
        onStop = {
            viewModel.leaveLoopback()
            host.stop()
        },
        onRestart = { host.restart() },
        onSetUp = { host.setUp(builtInPort) },
        onUninstall = { keepUserData ->
            viewModel.leaveLoopback()
            host.uninstall(keepUserData)
        },
    )
    return builtInState.supported
}

@HiltViewModel
class UpdateSettingsViewModel @Inject constructor(
    private val updateChecker: UpdateChecker,
) : ViewModel() {
    /** The manual update check; see [UpdateChecker.checkNow]. */
    suspend fun checkForUpdateNow(currentVersion: String): UpdateChecker.CheckOutcome =
        updateChecker.checkNow(currentVersion)
}

/**
 * Settings, About: the update-check switches, the check on demand and the in-app update, beside the
 * version they would replace. Not in the Google Play distribution, which has no updater.
 */
@Composable
fun UpdateSettingsRows(settings: AppSettings, onSet: ((AppSettings) -> AppSettings) -> Unit) {
    val viewModel: UpdateSettingsViewModel = hiltViewModel()
    val colors = DsTheme.colors
    // Beside the version, because that is what it is about, and off-switchable,
    // since it is the one request this app makes to anything but the harness.
    ToggleRow(
        stringResource(R.string.settings_update_check),
        settings.updateCheckEnabled,
        stringResource(R.string.settings_update_check_hint),
    ) { onSet { it.copy(updateCheckEnabled = !it.updateCheckEnabled) } }
    // Off unless asked for: it makes the check run in the background, once a day.
    ToggleRow(
        stringResource(R.string.settings_update_notify),
        settings.updateCheckEnabled && settings.updateNotifyEnabled,
        stringResource(R.string.settings_update_notify_hint),
        enabled = settings.updateCheckEnabled,
    ) { onSet { it.copy(updateNotifyEnabled = !it.updateNotifyEnabled) } }
    // The same check, on demand. Every outcome is reported: a button that says
    // nothing when there is nothing to offer looks broken.
    var checking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<UpdateChecker.CheckOutcome?>(null) }
    val scope = rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpacing.small)) {
        DsButton(
            text = stringResource(if (checking) R.string.common_loading else R.string.settings_update_check_now),
            icon = FeatherIcons.RefreshCw,
            onClick = {
                checking = true
                scope.launch {
                    try { checkResult = viewModel.checkForUpdateNow(BuildConfig.VERSION_NAME) } finally { checking = false }
                }
            },
            enabled = !checking,
            variant = DsButtonVariant.Outline,
            size = DsButtonSize.Small,
        )
        // A newer version is offered by the app's own update dialog, which the
        // checker raises; only the two outcomes that dialog cannot show are said here.
        when (val outcome = checkResult) {
            is UpdateChecker.CheckOutcome.UpToDate -> Text(
                stringResource(R.string.settings_update_up_to_date),
                style = DsType.small13,
                color = colors.labelTertiary,
                modifier = Modifier.weight(1f),
            )
            UpdateChecker.CheckOutcome.Unreachable -> Text(
                stringResource(R.string.settings_update_unreachable),
                style = DsType.small13,
                color = colors.warnLabel,
                modifier = Modifier.weight(1f),
            )
            is UpdateChecker.CheckOutcome.Available, is UpdateChecker.CheckOutcome.Dismissed, null -> Unit
        }
    }
    // The in-app update, beside the version it would replace. It stays here after
    // "Later" in the dialog, and shows the same progress the dialog does.
    LocalUpdateUi.current?.let { updateUi ->
        val latest by updateUi.latest.collectAsStateWithLifecycle()
        val updaterState by updateUi.state.collectAsStateWithLifecycle()
        (updaterState.update ?: latest)?.let { shown ->
            Text(
                stringResource(R.string.update_settings_available, shown.version),
                style = DsType.std14Strong,
                color = colors.labelPrimary,
            )
            UpdatePanel(shown, updaterState, updateUi)
        }
    }
}
