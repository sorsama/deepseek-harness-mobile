package com.labteto.dshmobile.models

import com.labteto.dshmobile.connection.ConnectionManager
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.HarnessClientFactory
import com.labteto.dshmobile.connection.HostsStore
import com.labteto.dshmobile.core.account.AccountFailure
import com.labteto.dshmobile.core.account.AccountPort
import com.labteto.dshmobile.core.account.DshAccountPort
import com.labteto.dshmobile.core.account.SignInRoute
import com.labteto.dshmobile.core.account.signInRoute
import com.labteto.dshmobile.core.account.toAccountFailure
import com.labteto.dshmobile.core.account.toSnapshot
import com.labteto.dshmobile.core.account.withAccountCapability
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.data.HarnessFeature
import com.labteto.dshmobile.data.SessionStore
import com.labteto.dshmobile.ui.screens.harnesssettings.StoreAccountPort
import com.labteto.dshmobile.ui.screens.harnesssettings.accountMetadata
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Whether DeepSeek account sign-in is available on a harness and where it currently stands. */
enum class AccountStatus {
    /** Not yet checked, disconnected, or the harness could not be reached. */
    Unknown,

    /** The harness does not expose DeepSeek account sign-in (older harness or plugin disabled). */
    Unavailable,

    /** Account sign-in is available and no DeepSeek account is currently signed in. */
    SignedOut,

    /** A browser sign-in attempt is currently in progress. */
    SigningIn,

    /** A DeepSeek account credential is stored on the harness. */
    SignedIn,
}

/** True when this harness supports DeepSeek sign-in and is not signed in yet. */
val AccountStatus.canSignIn: Boolean
    get() = this == AccountStatus.SignedOut || this == AccountStatus.SigningIn

/** True when DeepSeek account sign-in is available on this harness in any state. */
val AccountStatus.available: Boolean
    get() = this == AccountStatus.SignedOut || this == AccountStatus.SigningIn || this == AccountStatus.SignedIn

/** Which harness the app-root DeepSeek Account screen talks to. */
sealed interface AccountRequest {
    /** The harness the app is currently connected to. */
    data class Connected(val autoStart: Boolean = false) : AccountRequest

    /** The built-in harness on [port], whether or not the app is connected to it yet. */
    data class BuiltIn(val port: Int, val autoStart: Boolean = false) : AccountRequest
}

/** Resolved account port, sign-in route and auto-start flag for [AccountScreenHost]. */
class AccountTarget(
    val port: AccountPort,
    val route: SignInRoute,
    val autoStart: Boolean,
    val observeConnectedEvents: Boolean,
)

/**
 * Tracks DeepSeek account sign-in availability and status for both the connected harness and the
 * built-in harness on this phone (before and after connecting), and coordinates the single app-root
 * Account screen so a browser sign-in survives navigation changes underneath it.
 */
@Singleton
class AccountMonitor @Inject constructor(
    private val connection: ConnectionManager,
    private val clientFactory: HarnessClientFactory,
    private val hostsStore: HostsStore,
    private val sessions: SessionStore,
    private val modelSetupMonitor: ModelSetupMonitor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connected = MutableStateFlow(AccountStatus.Unknown)

    /** DeepSeek account status of the connected harness; Unknown while disconnected or unread. */
    val connected: StateFlow<AccountStatus> = _connected.asStateFlow()

    private val _connectedCanSignInOnPhone = MutableStateFlow(false)

    /** True when the connected harness is reached on this phone's loopback and supports browser sign-in. */
    val connectedCanSignInOnPhone: StateFlow<Boolean> = _connectedCanSignInOnPhone.asStateFlow()

    private val _builtIn = MutableStateFlow<Map<Int, AccountStatus>>(emptyMap())

    /** DeepSeek account status of the built-in harness on this phone, keyed by port. */
    val builtIn: StateFlow<Map<Int, AccountStatus>> = _builtIn.asStateFlow()

    private val _request = MutableStateFlow<AccountRequest?>(null)

    /** Which harness the app-root Account screen is open for, if any. */
    val request: StateFlow<AccountRequest?> = _request.asStateFlow()

    private val _revision = MutableStateFlow(0)

    /** Bumped whenever sign-in state changes so open screens (e.g. Models) reload live. */
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private var refreshingConnected: Job? = null

    init {
        scope.launch {
            connection.state
                .map { state ->
                    if (state.phase == ConnectionPhase.CONNECTED) state.host else null
                }
                .distinctUntilChanged { a, b ->
                    a?.authority == b?.authority && a?.isRelay == b?.isRelay && a?.useTls == b?.useTls && a?.basePath == b?.basePath
                }
                .collectLatest { host ->
                    if (host == null) {
                        _connected.value = AccountStatus.Unknown
                        _connectedCanSignInOnPhone.value = false
                    } else {
                        _connectedCanSignInOnPhone.value =
                            signInRoute(host.host, host.port, host.useTls, host.basePath, host.isRelay) is SignInRoute.OnThisPhone
                        readConnected()
                    }
                }
        }
        scope.launch {
            sessions.hostEvents.collect { (event, _) ->
                if (event == "deepseek-account/session-expired" || event == "plugin-manager/changed") {
                    refreshConnected()
                    val ports = _builtIn.value.keys
                    if (ports.isNotEmpty()) scope.launch { ports.forEach { probeBuiltIn(it) } }
                }
            }
        }
    }

    fun open(request: AccountRequest) {
        _request.value = request
    }

    fun closed() {
        _request.value = null
        refreshAll()
    }

    fun refreshConnected() {
        refreshingConnected?.cancel()
        refreshingConnected = scope.launch { readConnected() }
    }

    /** Probe the built-in harness on [port], connected or not. */
    suspend fun probeBuiltIn(port: Int): AccountStatus {
        val status = try {
            readStatus(builtInApi(port))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AccountStatus.Unknown
        }
        _builtIn.update { it + (port to status) }
        return status
    }

    /** Resolve the target port and sign-in route for [request], or null when offline. */
    suspend fun resolveTarget(request: AccountRequest): AccountTarget? = when (request) {
        is AccountRequest.BuiltIn -> {
            val config = hostsStore.ensureLoopbackHost(request.port)
            val fallback = clientFactory.clientFor(config)
            val apiProvider: () -> DshApiClient = {
                val state = connection.state.value
                val host = state.host
                if (state.phase == ConnectionPhase.CONNECTED && host != null && host.isLoopback && !host.isRelay && host.port == request.port) {
                    connection.connectedApi ?: fallback
                } else {
                    fallback
                }
            }
            AccountTarget(
                port = DshAccountPort(apiProvider, ::accountMetadata),
                route = SignInRoute.OnThisPhone("http://127.0.0.1:${request.port}"),
                autoStart = request.autoStart,
                observeConnectedEvents = true,
            )
        }
        is AccountRequest.Connected -> {
            val state = connection.state.value
            val host = state.host
            val hostKey = sessions.activeHostKey
            if (state.phase != ConnectionPhase.CONNECTED || host == null || hostKey == null) {
                null
            } else {
                AccountTarget(
                    port = StoreAccountPort(sessions, hostKey),
                    route = signInRoute(host.host, host.port, host.useTls, host.basePath, host.isRelay),
                    autoStart = request.autoStart,
                    observeConnectedEvents = true,
                )
            }
        }
    }

    /** Called by [AccountController] when sign-in finishes or signs out. */
    fun onSignInChanged() {
        scope.launch { sessions.refreshQuota(recheck = true) }
        modelSetupMonitor.changed()
        refreshAll()
        _revision.update { it + 1 }
    }

    private fun refreshAll() {
        refreshConnected()
        val ports = _builtIn.value.keys
        if (ports.isNotEmpty()) scope.launch { ports.forEach { probeBuiltIn(it) } }
    }

    private suspend fun readConnected() {
        val state = connection.state.value
        val api = connection.connectedApi
        if (state.phase != ConnectionPhase.CONNECTED || api == null) {
            _connected.value = AccountStatus.Unknown
            return
        }
        val result = try {
            sessions.featureCall(HarnessFeature.ACCOUNT, api) { api.accountState().withAccountCapability() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _connected.value = AccountStatus.Unknown
            return
        }
        _connected.value = statusOf(result)
    }

    private suspend fun builtInApi(port: Int): DshApiClient {
        val state = connection.state.value
        val host = state.host
        if (state.phase == ConnectionPhase.CONNECTED && host != null && host.isLoopback && !host.isRelay && host.port == port) {
            connection.connectedApi?.let { return it }
        }
        val config = hostsStore.ensureLoopbackHost(port)
        return clientFactory.clientFor(config)
    }

    private suspend fun readStatus(api: DshApiClient): AccountStatus = statusOf(api.accountState())

    private fun statusOf(result: RpcResult<com.labteto.dshmobile.core.wire.dto.AccountView>): AccountStatus = when (result) {
        is RpcResult.Ok -> {
            val snapshot = result.value.toSnapshot()
            when {
                snapshot.signedIn -> AccountStatus.SignedIn
                snapshot.progress != null -> AccountStatus.SigningIn
                else -> AccountStatus.SignedOut
            }
        }
        is RpcResult.Err -> when (result.error.toAccountFailure()) {
            AccountFailure.Unavailable -> AccountStatus.Unavailable
            else -> AccountStatus.Unknown
        }
    }
}
