package com.labteto.dshmobile.distribution

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.labteto.dshmobile.runtime.RuntimeAction
import com.labteto.dshmobile.runtime.RuntimeState
import com.labteto.dshmobile.runtime.nextPort
import com.labteto.dshmobile.runtime.termuxSectionStartsOpen
import com.labteto.dshmobile.ui.screens.connect.ConnectUiState
import com.labteto.dshmobile.ui.screens.connect.ConnectViewModel
import com.labteto.dshmobile.ui.screens.connect.LoopbackStatus
import com.labteto.dshmobile.ui.screens.runtime.BuiltInControlsViewModel
import com.labteto.dshmobile.ui.screens.runtime.BuiltInHarnessCard
import com.labteto.dshmobile.ui.screens.runtime.RuntimeControlPage
import com.labteto.dshmobile.ui.screens.runtime.RuntimeSetupPage
import com.labteto.dshmobile.ui.screens.runtime.RuntimeSystem
import com.labteto.dshmobile.ui.screens.runtime.TermuxDisclosure
import com.labteto.dshmobile.ui.theme.DsSpacing

/**
 * The GitHub distribution's built-in harness on the Connect screen: its card (with Termux behind
 * "Use Termux instead" where it can run), the set-up page and the control page.
 */
@Composable
fun rememberBuiltInConnect(viewModel: ConnectViewModel, state: ConnectUiState): BuiltInConnect {
    val controller = viewModel.controller
    val context = LocalContext.current
    // The same app-scoped host the view model hands the controller; this one is the concrete class.
    val host = hiltViewModel<BuiltInControlsViewModel>().host

    // Saveable: the pages are full-screen windows, and a rotation must not close one mid-set-up.
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    var controlsOpen by rememberSaveable { mutableStateOf(false) }
    var controlsAtLog by rememberSaveable { mutableStateOf(false) }

    fun builtInAction(action: RuntimeAction, recordAttempt: (() -> Unit) -> Unit) {
        when (action) {
            RuntimeAction.SetUp, RuntimeAction.ShowProgress -> setupOpen = true
            RuntimeAction.Start, RuntimeAction.RetryStart -> recordAttempt(controller::startBuiltIn)
            RuntimeAction.Stop -> controller.stopBuiltIn()
            RuntimeAction.Connect -> recordAttempt(controller::connectLoopback)
            RuntimeAction.Restart -> recordAttempt(controller::restartBuiltIn)
            RuntimeAction.RetryInstall -> {
                // On a metered network the page asks first; otherwise go straight on.
                if (!host.isMetered()) controller.setUpBuiltIn()
                setupOpen = true
            }
            RuntimeAction.FreeSpace -> RuntimeSystem.openStorageSettings(context)
            RuntimeAction.UpdateApp -> host.updateApp { RuntimeSystem.openAppUpdate(context) }
            RuntimeAction.UseOtherPort -> controller.startBuiltInOn(nextPort(state.loopbackPort))
            RuntimeAction.OpenControls, RuntimeAction.ShowLog -> {
                controlsAtLog = action == RuntimeAction.ShowLog
                controlsOpen = true
            }
        }
    }

    // Whether "Use Termux instead" starts open is decided once per app process, when the screen
    // first knows what answers on the port; after that it is the person's to open and close. Kept
    // in the view model: this screen leaves composition for Settings, and deciding again on the
    // way back would read a probe result from before the harness changed.
    var termuxDefault by viewModel.termuxDefault
    var termuxChosen by viewModel.termuxChosen
    val termuxNow = termuxSectionStartsOpen(
        builtIn = state.builtIn,
        termuxInstalled = state.termuxInstalled,
        termuxPermission = state.termuxPermission,
        termuxAutoStart = state.autoStartLoopbackHarness,
        control = state.harnessControl,
        loopback = state.loopback,
    )
    LaunchedEffect(state.loopback is LoopbackStatus.Unknown) {
        if (termuxDefault == null && state.loopback !is LoopbackStatus.Unknown) termuxDefault = termuxNow
    }
    val termuxOpen = termuxChosen ?: termuxDefault ?: termuxNow

    return BuiltInConnect(
        onAction = { action -> builtInAction(action) { it() } },
        onLoopbackShown = {
            if (host.state.value.runtime == RuntimeState.NotInstalled) host.refreshRelease()
        },
        loopbackCard = { recordAttempt, thisPhoneCard ->
            val card = state.builtInCard
            if (card == null) {
                thisPhoneCard(recordAttempt)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.medium)) {
                    BuiltInHarnessCard(
                        card = card,
                        builtIn = state.builtIn,
                        port = state.loopbackPort,
                        onAction = { builtInAction(it, recordAttempt) },
                    )
                    TermuxDisclosure(open = termuxOpen, onToggle = { termuxChosen = !termuxOpen }) {
                        thisPhoneCard(recordAttempt)
                    }
                }
            }
        },
        pages = {
            if (setupOpen && state.builtIn.supported) {
                RuntimeSetupPage(
                    host = host,
                    state = state.builtIn,
                    connectStage = state.stage,
                    onSetUp = controller::setUpBuiltIn,
                    onConnect = controller::connectLoopback,
                    onAction = { action -> builtInAction(action) { it() } },
                    // Closing the page changes nothing: the set-up carries on, and ends by itself.
                    onClose = { setupOpen = false },
                )
            }
            if (controlsOpen && state.builtIn.supported) {
                RuntimeControlPage(
                    host = host,
                    port = state.loopbackPort,
                    autoStart = state.autoStartBuiltInHarness,
                    onAutoStartChange = { controller.setAuto("autoStartBuiltIn", it) },
                    onStart = controller::startBuiltIn,
                    onStop = controller::stopBuiltIn,
                    onRestart = controller::restartBuiltIn,
                    onSetUp = {
                        controlsOpen = false
                        setupOpen = true
                    },
                    onAction = { action -> builtInAction(action) { it() } },
                    onClose = { controlsOpen = false },
                    onUninstall = { keep -> host.uninstall(keepUserData = keep) },
                    scrollToLog = controlsAtLog,
                )
            }
        },
    )
}
