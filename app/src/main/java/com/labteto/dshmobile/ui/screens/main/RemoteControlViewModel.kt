package com.labteto.dshmobile.ui.screens.main

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.labteto.dshmobile.connection.AppSettings
import com.labteto.dshmobile.connection.ConnectionManager
import com.labteto.dshmobile.connection.ConnectionUiState
import com.labteto.dshmobile.connection.DiscoveryEngine
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.connection.HostsStore
import com.labteto.dshmobile.connection.ProbeOutcome
import com.labteto.dshmobile.connection.ProbeTimeouts
import com.labteto.dshmobile.models.AccountMonitor
import com.labteto.dshmobile.models.AccountRequest
import com.labteto.dshmobile.models.AccountStatus
import com.labteto.dshmobile.models.ModelReadiness
import com.labteto.dshmobile.models.ModelSetupMonitor
import com.labteto.dshmobile.models.ModelsRequest
import com.labteto.dshmobile.termux.HarnessControl
import com.labteto.dshmobile.termux.TermuxHarnessController
import com.labteto.dshmobile.ui.screens.connect.LoopbackStatus
import com.labteto.dshmobile.ui.screens.connect.toLoopbackStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State and actions behind the sidebar's pinned remote bar and its Remote Control sheet:
 * Disconnect, Reconnect, quick host switching, shortcuts, local harness controls, and live
 * sidebar/connection preferences.
 */
@HiltViewModel
class RemoteControlViewModel @Inject constructor(
    private val hostsStore: HostsStore,
    private val connectionManager: ConnectionManager,
    private val termux: TermuxHarnessController,
    private val discoveryEngine: DiscoveryEngine,
    private val modelSetupMonitor: ModelSetupMonitor,
    private val accountMonitor: AccountMonitor,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = hostsStore.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AppSettings(),
    )

    val hosts: StateFlow<List<HostConfig>> = hostsStore.hosts.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val connectionState: StateFlow<ConnectionUiState> = connectionManager.state

    val modelReadiness: StateFlow<ModelReadiness> = modelSetupMonitor.connected

    val accountStatus: StateFlow<AccountStatus> = accountMonitor.connected

    val canSignInOnPhone: StateFlow<Boolean> = accountMonitor.connectedCanSignInOnPhone

    val termuxInstalled: Boolean get() = termux.termuxInstalled

    val harnessControl: StateFlow<HarnessControl> = termux.state

    private val _loopback = MutableStateFlow<LoopbackStatus>(LoopbackStatus.Unknown)
    val loopback: StateFlow<LoopbackStatus> = _loopback.asStateFlow()

    val loopbackPort: StateFlow<Int> = hostsStore.hosts
        .map { list -> list.firstOrNull { it.isLoopback && !it.isRelay }?.port ?: DEFAULT_PORT }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_PORT)

    init {
        viewModelScope.launch {
            var previous: HarnessControl = HarnessControl.Idle
            termux.state.collect { control ->
                val settledAfterStop = previous is HarnessControl.Stopping && control is HarnessControl.Idle
                if (control is HarnessControl.Started || settledAfterStop) refreshLoopback()
                previous = control
            }
        }
    }

    fun disconnect() {
        connectionManager.disconnect()
    }

    fun reconnect() {
        connectionManager.reconnectIfNeeded()
    }

    /** Switch straight to another remembered harness without returning to the Connect screen first. */
    fun switchHost(target: HostConfig) {
        viewModelScope.launch {
            connectionManager.connect(target)
        }
    }

    /** Persist a setting change and immediately align the background service when toggled. */
    fun set(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val previous = hostsStore.settingsOnce()
            hostsStore.setSetting(transform)
            val updated = hostsStore.settingsOnce()
            if (updated.keepConnectedInBackground != previous.keepConnectedInBackground) {
                connectionManager.syncBackgroundService(updated.keepConnectedInBackground)
            }
        }
    }

    fun refreshModelReadiness() {
        modelSetupMonitor.refreshConnected()
        accountMonitor.refreshConnected()
    }

    fun openModels() {
        modelSetupMonitor.open(ModelsRequest.Connected)
    }

    fun openAccount(autoStart: Boolean) {
        accountMonitor.open(AccountRequest.Connected(autoStart = autoStart))
    }

    fun refreshLoopback() {
        viewModelScope.launch {
            val port = loopbackPort.value
            val known = hostsStore.hosts.first().firstOrNull { it.isLoopback && !it.isRelay && it.port == port }
            _loopback.value = runCatching {
                discoveryEngine.probeOutcome(LOOPBACK, port, ProbeTimeouts.Manual, preflight = true, config = known)
            }.getOrElse { ProbeOutcome.Other(it.message ?: "probe failed") }.toLoopbackStatus()
        }
    }

    fun hasTermuxPermission(): Boolean = termux.hasPermission()

    fun openTermuxIntent(): Intent? = termux.launchTermuxIntent()

    fun startTermuxHarness() = termux.start(loopbackPort.value)

    fun stopTermuxHarness() {
        leaveLoopback()
        termux.stop(loopbackPort.value)
    }

    fun acknowledgeHarnessControl() = termux.acknowledge()

    fun leaveLoopback() {
        val active = connectionManager.state.value.host
        if (active != null && active.isLoopback && active.port == loopbackPort.value) {
            connectionManager.disconnect()
        }
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val DEFAULT_PORT = 3080
    }
}
