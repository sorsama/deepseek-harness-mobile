package com.labteto.dshmobile.distribution

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.labteto.dshmobile.BuildConfig
import com.labteto.dshmobile.R
import com.labteto.dshmobile.runtime.RuntimeUpdates
import com.labteto.dshmobile.termux.HarnessControl
import com.labteto.dshmobile.termux.HarnessControlFailure
import com.labteto.dshmobile.termux.TermuxHarnessController
import com.labteto.dshmobile.termux.TermuxScripts
import com.labteto.dshmobile.ui.update.LocalUpdateUi
import com.labteto.dshmobile.ui.update.UpdateDialog
import com.labteto.dshmobile.ui.update.UpdateUiController
import com.labteto.dshmobile.ui.update.UpdatedDialog
import com.labteto.dshmobile.update.AppJustUpdatedTracker
import com.labteto.dshmobile.update.AvailableUpdate
import com.labteto.dshmobile.update.InAppUpdater
import com.labteto.dshmobile.update.JustUpdated
import com.labteto.dshmobile.update.PauseReason
import com.labteto.dshmobile.update.UpdateChecker
import com.labteto.dshmobile.update.UpdaterState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The GitHub distribution's updater, as the app root drives it: the release check on every return to
 * the foreground, the in-app download and install (with the activity-result launchers it needs, kept
 * above any dialog or card that starts them), the update dialog and the "Updated to x.y.z" dialog.
 * [content] is the rest of the app; it can read [LocalUpdateUi] (Settings does).
 *
 * The Google Play distribution has none of this: its `UpdatesHost` only shows [content].
 */
@Composable
fun UpdatesHost(
    toast: (String) -> Unit,
    showSettings: Boolean,
    content: @Composable () -> Unit,
) {
    val viewModel: UpdatesViewModel = hiltViewModel()
    val update by viewModel.availableUpdate.collectAsStateWithLifecycle()
    // On every return to the foreground, not just the first composition: the checker decides
    // whether enough time has passed to ask GitHub again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkForUpdate(BuildConfig.VERSION_NAME) }

    // Hidden, not dismissed: an install that was handed to Termux should not also record
    // the release as declined, or a failed download would never be offered again.
    var updateHidden by rememberSaveable { mutableStateOf(false) }
    val harnessControl by viewModel.harnessControl.collectAsStateWithLifecycle()
    val installFailed = (harnessControl as? HarnessControl.Failed)?.reason as? HarnessControlFailure.InstallFailed
    val installFailedText = installFailed?.let { stringResource(R.string.update_install_failed, it.detail) }
    LaunchedEffect(installFailedText) {
        if (installFailedText != null) {
            toast(installFailedText)
            viewModel.acknowledgeHarnessControl()
            updateHidden = false
        }
    }

    // ---- In-app update: the launchers live here, above any dialog or card that starts them,
    // because the system pages they open outlast both.
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.installPermissionReturned() }
    val installPromptLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.installPromptReturned() }
    val updateUi = remember(viewModel) {
        UpdateUiController(
            state = viewModel.updaterState,
            latest = viewModel.latestUpdate,
            download = viewModel::downloadUpdate,
            cancel = viewModel::cancelUpdate,
            installAnyway = viewModel::installUpdateAnyway,
            install = viewModel::installUpdate,
            requestPermission = {
                viewModel.installPermissionRequested()
                runCatching { installPermissionLauncher.launch(viewModel.installPermissionIntent()) }
                    .onFailure { viewModel.installPermissionReturned() }
            },
            acknowledge = viewModel::acknowledgeUpdate,
            openUrl = { url -> runCatching { uriHandler.openUri(url) } },
        )
    }
    // The system's own "Do you want to install this update?" Collected only while the app is
    // in front, so a prompt that arrives in the background waits until the person is back.
    LaunchedEffect(updaterState) {
        val installing = updaterState as? UpdaterState.Installing ?: return@LaunchedEffect
        val prompt = installing.confirm ?: return@LaunchedEffect
        if (installing.confirmShown) return@LaunchedEffect
        viewModel.installPromptShown()
        runCatching { installPromptLauncher.launch(prompt) }.onFailure { viewModel.installPromptReturned() }
    }
    // A step that needs the person (a question, a refusal, a failure) brings a hidden dialog
    // back, unless Settings is open: its About card shows the same panel.
    LaunchedEffect(updaterState::class) {
        val needsPerson = updaterState is UpdaterState.ConfirmMetered ||
            updaterState is UpdaterState.ConfirmUnverified ||
            updaterState is UpdaterState.NeedsPermission ||
            updaterState is UpdaterState.Rejected ||
            updaterState is UpdaterState.InstallFailed ||
            (updaterState as? UpdaterState.Paused)?.reason?.let { it != PauseReason.Interrupted } == true
        if (needsPerson && !showSettings) updateHidden = false
    }

    CompositionLocalProvider(LocalUpdateUi provides updateUi) {
        content()
    }

    // Offered over whatever is on screen, and only once per release: "Later" records the
    // version, so the next launch is quiet until there is a newer one. Closing the dialog
    // while a download runs only hides it.
    update?.takeIf { !updateHidden }?.let { available ->
        val installStarted = stringResource(R.string.update_install_started)
        val copied = stringResource(R.string.common_copied)
        UpdateDialog(
            update = available,
            state = updaterState,
            ui = updateUi,
            installCommand = viewModel.installCommand(available),
            onInstallViaTermux = if (viewModel.termuxInstalled && available.apk != null) {
                {
                    viewModel.installViaTermux(available)
                    toast(installStarted)
                    updateHidden = true
                }
            } else {
                null
            },
            hasTermuxPermission = viewModel::hasTermuxPermission,
            onCopied = { toast(copied) },
            onLater = { viewModel.dismissUpdate(available.version) },
            onHide = {
                updateHidden = true
                viewModel.acknowledgeUpdate()
            },
        )
    }

    val justUpdated by viewModel.justUpdated.collectAsStateWithLifecycle()
    justUpdated?.let { updated ->
        UpdatedDialog(updated, onOpenUrl = updateUi.openUrl, onDismiss = viewModel::dismissJustUpdated)
    }
}

/** The updater and the harness release check, for [UpdatesHost]. */
@HiltViewModel
class UpdatesViewModel @Inject constructor(
    private val updateChecker: UpdateChecker,
    private val termux: TermuxHarnessController,
    private val runtimeUpdates: RuntimeUpdates,
    private val updater: InAppUpdater,
    justUpdatedTracker: AppJustUpdatedTracker,
) : ViewModel() {

    /** A newer release to offer, or null. See [UpdateChecker]. */
    val availableUpdate: StateFlow<AvailableUpdate?> = updateChecker.available

    /** Safe to call on every resume: the checker rate-limits itself. */
    fun checkForUpdate(currentVersion: String) {
        viewModelScope.launch { updateChecker.checkOnce(currentVersion) }
        // The built-in harness's own release check; it rate-limits itself the same way.
        runtimeUpdates.onAppOpen()
    }

    fun dismissUpdate(version: String) {
        viewModelScope.launch { updateChecker.dismiss(version) }
    }

    // ---- In-app update ----------------------------------------------------------------

    /** The newest release ahead of this build, even one the person declined; for Settings. */
    val latestUpdate: StateFlow<AvailableUpdate?> = updateChecker.latest

    /** Download, check and install; see [InAppUpdater]. */
    val updaterState: StateFlow<UpdaterState> = updater.state

    fun downloadUpdate(update: AvailableUpdate, allowMetered: Boolean) = updater.download(update, allowMetered)
    fun cancelUpdate() = updater.cancel()
    fun installUpdateAnyway() = updater.installAnyway()
    fun installUpdate() = updater.install()
    fun acknowledgeUpdate() = updater.acknowledge()
    fun installPermissionRequested() = updater.permissionRequested()
    fun installPermissionReturned() = updater.permissionReturned()
    fun installPromptShown() = updater.confirmShown()
    fun installPromptReturned() = updater.confirmReturned()
    fun installPermissionIntent() = updater.permissionIntent()

    private val _justUpdated = MutableStateFlow(justUpdatedTracker.tracker.consume())

    /** "Updated to x.y.z", once, on the first launch after an in-app update. */
    val justUpdated: StateFlow<JustUpdated?> = _justUpdated.asStateFlow()

    fun dismissJustUpdated() {
        _justUpdated.value = null
    }

    // ---- Install via Termux ---------------------------------------------------------

    val termuxInstalled: Boolean get() = termux.termuxInstalled

    /** The Termux controller's state, so the update dialog can report a failed install. */
    val harnessControl: StateFlow<HarnessControl> = termux.state

    fun hasTermuxPermission(): Boolean = termux.hasPermission()

    /** Download [update]'s APK inside Termux, verify it, and open the package installer. */
    fun installViaTermux(update: AvailableUpdate) {
        val apk = update.apk ?: return
        termux.installUpdate(update.version, apk.url, apk.name, update.checksums?.url)
    }

    /** The same download-and-open as one line, for a shell that reaches the phone over SSH. */
    fun installCommand(update: AvailableUpdate): String? {
        val apk = update.apk ?: return null
        return runCatching { TermuxScripts.installOneLiner(apk.url, apk.name) }.getOrNull()
    }

    fun acknowledgeHarnessControl() = termux.acknowledge()
}
