package com.labteto.dshmobile.ios

import com.labteto.dshmobile.connection.ConnectStage
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.ConnectionUiState
import com.labteto.dshmobile.connection.DiscoveredHost
import com.labteto.dshmobile.connection.HarnessConnection
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.connection.ProbeOutcome
import com.labteto.dshmobile.connection.ProbeTimeouts
import com.labteto.dshmobile.connection.harnessBaseUrl
import com.labteto.dshmobile.connection.probeOutcomeOf
import com.labteto.dshmobile.core.wire.ConnectionLoop
import com.labteto.dshmobile.core.wire.ConnectionState
import com.labteto.dshmobile.core.wire.DefaultNetworkWatch
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.GenerationFailure
import com.labteto.dshmobile.core.wire.HandshakeStep
import com.labteto.dshmobile.core.wire.HarnessSession
import com.labteto.dshmobile.core.wire.HostGeneration
import com.labteto.dshmobile.core.wire.KtorPlainHttp
import com.labteto.dshmobile.core.wire.KtorRpcTransport
import com.labteto.dshmobile.core.wire.LoopConfig
import com.labteto.dshmobile.core.wire.LoopSinks
import com.labteto.dshmobile.core.wire.RemoteStreamMux
import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.core.wire.SessionExchange
import com.labteto.dshmobile.core.wire.TransportFailure
import com.labteto.dshmobile.core.wire.TransportFailures
import com.labteto.dshmobile.core.wire.darwinHttpClient
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.core.wire.dto.REMOTE_STREAM_MUX_PATH
import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import com.labteto.dshmobile.core.wire.platformMuxSocketFactory
import com.labteto.dshmobile.data.SessionStore
import com.labteto.dshmobile.models.isLoopbackHost
import com.labteto.dshmobile.ui.screens.connect.ConnectController
import com.labteto.dshmobile.ui.screens.connect.ConnectFailure
import com.labteto.dshmobile.ui.screens.connect.ConnectFeatures
import com.labteto.dshmobile.ui.screens.connect.ConnectNetwork
import com.labteto.dshmobile.ui.screens.connect.HarnessSignIn
import com.labteto.dshmobile.ui.screens.connect.NoLoopbackHarness
import com.labteto.dshmobile.ui.screens.pair.PairController
import io.ktor.client.HttpClient
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.Foundation.NSProcessInfo

/*
 * The iOS halves of the ports `ConnectController` asks for (ConnectPorts.kt in commonMain): the
 * Darwin HTTP client for probes and sign-in, the Darwin mux socket for the live connection,
 * NSUserDefaults and the Keychain for what is remembered (IosConnectStore.kt, IosKeychain.kt).
 *
 * They are the same sequences the Android adapters run over OkHttp: `probeHarness` (`desktopFiles/canOpen`,
 * falling back on 404 to `session/canOpenWorkspacePath` and then `session/list`) decides what answered, then
 * `ConnectionLoop` opens the mux and reads the ready frame.
 */

/** What the iOS Connect screen offers today; see [ConnectFeatures]. */
internal val IosConnectFeatures = ConnectFeatures(
    // iOS does not allow the background processes Termux relies on, so there is no harness on the device.
    thisPhone = false,
    // Relay mode, with the Pair screen behind it (a QR read with AVFoundation, or a typed address and passcode).
    // The relay's token is in the Keychain, its key is pinned on every connection, and there is no mDNS
    // browse or port knock to find a relay, so Relay mode lists the ones this device has paired with.
    relay = true,
    // The sweep needs this device's own addresses and the Local Network permission decisions (docs/IOS.md).
    discovery = false,
    // There is no Settings screen on iOS yet.
    settings = false,
)

/**
 * The Darwin HTTP clients of the app: one shared client for everything that is not pinned, and one per relay key.
 *
 * Each client is its own `NSURLSession` with its own connection pool, so building one per call (which the probes of a
 * pinned relay used to do) threw away every kept-alive connection; the Android app keeps one `OkHttpClient` per pin
 * for the same reason (`HarnessClientFactory`). There is one relay in use at a time and the key is a short hash, so
 * the map stays small, and the clients live as long as the app.
 *
 * The pairing calls are not served from here: before a relay is paired there is no key to pin, and the client that
 * learns the key is a different one (see `IosPairPorts`).
 */
internal class DarwinClients(val shared: HttpClient = darwinHttpClient()) {
    private val mutex = Mutex()
    private val pinned = mutableMapOf<String, HttpClient>()

    /** The client for a relay with key [pin], or the shared one when nothing is pinned. */
    suspend fun forPin(pin: String?): HttpClient =
        if (pin == null) shared else mutex.withLock { pinned.getOrPut(pin) { darwinHttpClient(pinnedSpkiSha256 = pin) } }

    /** The client [config] is reached with: its relay key when it is a relay paired over TLS, the shared one otherwise. */
    suspend fun forHost(config: HostConfig?): HttpClient =
        forPin(config?.takeIf { it.isRelay && it.useTls }?.relayFingerprint)
}

/**
 * Probing an address over the Darwin engine. No sweep, no relay browsing, no raw-socket pre-flight.
 *
 * [onProbe] hears one `DSH_PROBE authority=… outcome=…` line per probe; null outside a debug launch that asks for
 * reports. It says which call failed when a row reads Unreachable.
 */
internal class IosConnectNetwork(
    private val clients: DarwinClients,
    private val sessions: KeychainSessionStore,
    private val relayTokens: KeychainRelayTokens,
    private val onProbe: ((String) -> Unit)? = null,
) : ConnectNetwork {

    /**
     * Reachability probe via `DshApiClient.probeHarness` (`desktopFiles/canOpen`, with 404-only fallback to
     * `session/canOpenWorkspacePath` and `session/list`), matching Android's probe. Failures arrive classified
     * (refused, timeout, DNS, 403 for the `Host` fence, 401 for no browser session, not a harness, TLS).
     * [preflight] is Android's raw-socket check that separates a drop from a refusal; `NSURLSession` reports the
     * two apart by itself, so it is not made here.
     */
    override suspend fun probeOutcome(
        host: String,
        port: Int,
        timeouts: ProbeTimeouts,
        preflight: Boolean,
        useTls: Boolean,
        config: HostConfig?,
        basePath: String,
    ): ProbeOutcome {
        val outcome = probeOnce(host, port, timeouts, useTls, config, basePath)
        onProbe?.invoke(
            "DSH_PROBE authority=${config?.authority ?: "$host:$port"} outcome=${outcome::class.simpleName} " +
                "home=${(outcome as? ProbeOutcome.Reachable)?.description?.home}",
        )
        return outcome
    }

    private suspend fun probeOnce(
        host: String,
        port: Int,
        timeouts: ProbeTimeouts,
        useTls: Boolean,
        config: HostConfig?,
        basePath: String,
    ): ProbeOutcome {
        val base = config?.baseUrl ?: harnessBaseUrl(host, port, useTls, basePath)
        val relay = config?.isRelay == true
        // A paired relay is probed through its own record, which carries the transport, the pin and the
        // credential together: a client that enforces the relay's key, and its bearer token. Without them a
        // relay can only answer 403, which would grey out every relay card the moment it was drawn. A relay
        // paired over TLS with no key on record gets the ordinary client, which refuses a self-signed
        // certificate honestly instead of trusting it. The pinned client is the one the live connection uses too.
        val http = clients.forHost(config)
        val api = try {
            DshApiClient(
                KtorRpcTransport(
                    baseUrl = base,
                    client = http,
                    connectTimeoutMs = timeouts.connectMs,
                    readTimeoutMs = timeouts.readMs,
                    authorization = if (relay) relayTokens.authorization(config!!.id) else null,
                    // Behind a relay the relay holds the harness session and injects it upstream, so the
                    // phone sends none (the relay strips the header anyway).
                    cookie = if (relay) null else config?.let { sessions.cookie(it.id) },
                ),
            )
        } catch (e: IllegalArgumentException) {
            return ProbeOutcome.Other(e.message ?: "not an address")
        }
        return when (val result = api.probeHarness()) {
            is RpcResult.Ok -> ProbeOutcome.Reachable(if (config == null) null else describeHome(api))
            is RpcResult.Err -> probeOutcomeOf(TransportFailures.of(result.error), relay = relay, detail = result.error.message)
        }
    }

    /** The host's home, for a host worth a second call: a directory listing carries it. */
    private suspend fun describeHome(api: DshApiClient): HostDescription? =
        (api.hostListDirectory() as? RpcResult.Ok)?.value?.home?.let { HostDescription(it) }

    override suspend fun scan(
        ports: List<Int>,
        onProgress: (probed: Int, total: Int) -> Unit,
        onFound: (DiscoveredHost) -> Unit,
    ): List<DiscoveredHost> = emptyList()

    override suspend fun scanForRelays(onFound: (DiscoveredHost) -> Unit): List<DiscoveredHost> = emptyList()

    override suspend fun browseRelays(onFound: (DiscoveredHost) -> Unit): List<DiscoveredHost> = emptyList()

    /** There is no sweep to be out of range of, so no address is refused for being off this device's /24. */
    override suspend fun isOnLocalSubnet(host: String): Boolean = true

    override suspend fun localSubnetLabel(): String? = null

    /** No reverse DNS: the address is its own name. */
    override suspend fun hostLabel(address: String): String = address
}

/** The launch-token exchange over the Darwin engine; the session it returns goes to the Keychain. */
internal class IosHarnessSignIn(
    private val client: HttpClient,
    private val sessions: KeychainSessionStore,
) : HarnessSignIn {
    override suspend fun pair(hostId: String, baseUrl: String, tokenInput: String): SessionExchange {
        val token = HarnessSession.tokenFrom(tokenInput) ?: return SessionExchange.Refused(0)
        val outcome = HarnessSession.exchange(baseUrl, token, KtorPlainHttp(client))
        if (outcome is SessionExchange.Granted) sessions.put(hostId, outcome.cookie)
        return outcome
    }
}

/**
 * The live connection to one harness: the connection loop over the Darwin mux socket, what it reports, the
 * host's event frames, and a unary client for the screens behind it. The Android `ConnectionManager` minus the
 * foreground service, which iOS does not allow: the socket does not outlive the app's time in the background, so
 * [reconnectIfNeeded] starts a fresh generation when the app comes back.
 */
internal class IosConnectionLink(
    private val store: UserDefaultsConnectStore,
    private val sessions: KeychainSessionStore,
    private val relayTokens: KeychainRelayTokens,
    private val clients: DarwinClients,
) : HarnessConnection {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(ConnectionUiState())
    override val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    private var loop: ConnectionLoop? = null
    private var activeHost: HostConfig? = null

    /** Handshakes completed over the link's life: each CONNECTED state is numbered (`connectedGeneration`). */
    private var generationsOpened = 0

    @Volatile
    override var generation: HostGeneration? = null
        private set

    @Volatile
    override var connectedApi: DshApiClient? = null
        private set

    private val _eventFrames = MutableSharedFlow<RemoteEventFrame>(extraBufferCapacity = EVENT_BUFFER)
    override val eventFrames: SharedFlow<RemoteEventFrame> = _eventFrames.asSharedFlow()

    private val sinks = object : LoopSinks {
        override fun onEventFrame(frame: RemoteEventFrame) {
            _eventFrames.tryEmit(frame)
        }

        override fun onConnected(generation: HostGeneration) {
            connectedAt = openingSince
            this@IosConnectionLink.generation = generation
            val host = activeHost
            if (host != null) {
                scope.launch {
                    store.touchHost(host.id)
                    // The ready frame's home, so a relay row has a subtitle even when it refuses the
                    // directory listing the probe would otherwise read it from.
                    store.cacheDescription(host.id, generation.description)
                }
            }
            // Numbered, so a reconnect is a new value even to a collector that missed the drop before it: the
            // state is otherwise equal to the last generation's (see ConnectionUiState.connectedGeneration).
            generationsOpened += 1
            _state.value = ConnectionUiState(
                phase = ConnectionPhase.CONNECTED,
                host = host,
                description = generation.description,
                stage = ConnectStage.Connected,
                failure = null,
                attempts = 0,
                hasConnected = true,
                connectedGeneration = generationsOpened,
            )
        }

        override fun onStateChange(state: ConnectionState) {
            val current = _state.value
            val phase = when {
                state == ConnectionState.CONNECTED -> ConnectionPhase.CONNECTED
                // The first generation is not a reconnect; see ConnectionManager for why that matters.
                current.hasConnected -> ConnectionPhase.RECONNECTING
                else -> ConnectionPhase.CONNECTING
            }
            // Does not clear `failure`: the loop emits this on every retry, and clearing it would erase
            // the explanation a fraction of a second after showing it.
            _state.value = current.copy(phase = phase)
        }

        override fun onHandshakeStep(step: HandshakeStep) {
            if (step == HandshakeStep.OPENING_MUX) openingSince = uptimeMs()
            val stage = when (step) {
                HandshakeStep.OPENING_MUX -> ConnectStage.OpeningStreams
                HandshakeStep.AWAITING_READY -> ConnectStage.Verifying
            }
            _state.value = _state.value.copy(stage = stage)
        }

        override fun onGenerationFailed(attempt: Int, failure: GenerationFailure) {
            val host = activeHost
            _state.value = _state.value.copy(
                failure = ConnectFailure.from(failure, relay = host?.isRelay == true),
                attempts = attempt,
            )
            if (host != null && isTerminalForRelay(host, failure)) stopRetrying()
        }
    }

    /**
     * Whether this failure means retrying is pointless against [host] (`ConnectionManager`'s rule).
     *
     * A relay answers 403 for a missing, expired or revoked credential, and none of those come back on
     * their own; a changed certificate is the same kind of fact, and so is the harness behind the relay
     * refusing the relay's own request. The loop's default is to retry forever, which against a relay that
     * revoked this device is a request every few seconds until the app is killed.
     */
    private fun isTerminalForRelay(host: HostConfig, failure: GenerationFailure): Boolean {
        if (!host.isRelay) return false
        val kind = when (failure) {
            is GenerationFailure.MuxFailed -> failure.kind
            is GenerationFailure.ReadyFailed -> TransportFailures.of(failure.error)
            is GenerationFailure.MuxTimedOut -> null
        }
        return kind == TransportFailure.TRUST_FENCE ||
            kind == TransportFailure.CERTIFICATE_PIN ||
            kind == TransportFailure.UNAUTHENTICATED
    }

    /** Stop the loop but keep the failure on screen: pairing again is the fix, and the screen has to say so. */
    private fun stopRetrying() {
        unwatchDefaultNetwork()
        loop?.stop()
        loop = null
        _state.value = _state.value.copy(phase = ConnectionPhase.DISCONNECTED, stage = ConnectStage.Idle, attempts = 0)
    }

    override suspend fun connect(config: HostConfig) {
        disconnect()
        activeHost = config
        _state.value = ConnectionUiState(
            phase = ConnectionPhase.CONNECTING,
            host = config,
            stage = ConnectStage.OpeningStreams,
        )
        startLoop(config)
        store.upsertHost(config)
    }

    /**
     * Build the unary client and the mux for [config] and start a loop over them.
     *
     * The credential this device holds for the host is read for each start (a sign-in is a new attempt, and a relay
     * token can change while the app is in the background). A harness reached directly takes the browser session it
     * issued; a relay takes the bearer token it minted at pairing, and holds the harness session itself, so none is
     * sent (and the relay would strip it anyway). A relay on TLS is reached only with the key it was paired with: the
     * socket and the unary client both verify the leaf certificate against it, with no fallback to system validation.
     */
    private suspend fun startLoop(config: HostConfig) {
        val relay = config.isRelay
        val cookie = if (relay) null else sessions.cookie(config.id)
        val authorization = if (relay) relayTokens.authorization(config.id) else null
        // The transport's own 30 s defaults, as Android's live client has: a long `session/page` on a big session
        // is not a stalled request. Probes keep their short clocks.
        connectedApi = DshApiClient(
            KtorRpcTransport(
                baseUrl = config.baseUrl,
                client = clients.forHost(config),
                authorization = authorization,
                cookie = cookie,
            ),
        )
        val socketFactory = platformMuxSocketFactory(
            url = config.baseUrl + REMOTE_STREAM_MUX_PATH,
            authorization = authorization,
            cookie = cookie,
            connectTimeoutMs = MUX_CONNECT_TIMEOUT_MS,
            pinnedSpkiSha256 = config.relayFingerprint.takeIf { relay && config.useTls },
        )
        // A disconnect or another connect may have happened while the credential was read.
        if (activeHost !== config) return
        val next = ConnectionLoop(muxFactory = { RemoteStreamMux(socketFactory) }, sinks = sinks, config = LoopConfig())
        loop = next
        next.start()
        watchDefaultNetwork(config)
    }

    /** The path monitor and the debouncer behind it, while a connection to a host reached over a network is wanted. */
    private var networkMonitor: IosDefaultNetwork? = null

    /**
     * [uptimeMs] when the current generation started opening its socket ([openingSince]), and the same
     * reading carried over to the generation that connected ([connectedAt]). A socket opened after the
     * default network changed is bound to the new network; one opened before it is not, even if its
     * handshake finished later.
     */
    @Volatile
    private var openingSince = 0L

    @Volatile
    private var connectedAt = 0L

    /**
     * Reconnect as soon as the phone's default network changes (Wi-Fi to mobile data and back), as the
     * Android `ConnectionManager` does with `registerDefaultNetworkCallback`.
     *
     * Without this a quick switch cost two drops: the socket died with the old network, the loop
     * reconnected after its backoff over whatever network was the default at that instant, and when the
     * preferred network came back the old one was torn down under the socket a second time, mid-turn.
     * Reconnecting on the change itself moves the socket to the new network once, with the backoff reset.
     *
     * Skipped for a harness on this device (the simulator's 127.0.0.1, a port forward on localhost): a
     * loopback socket does not ride any network.
     */
    private fun watchDefaultNetwork(host: HostConfig) {
        unwatchDefaultNetwork()
        if (host.isLoopback || isLoopbackHost(host.host)) return
        val watch = DefaultNetworkWatch(scope, clock = this::uptimeMs) { changedAt ->
            // A generation whose socket was opened after the change rides the new default network already
            // (the loop often gets there first when the old network died outright), so dropping it would
            // only cost a second reconnect.
            if (_state.value.phase == ConnectionPhase.CONNECTED && connectedAt >= changedAt) return@DefaultNetworkWatch
            loop?.reconnectNow()
        }
        val monitor = IosDefaultNetwork(watch)
        networkMonitor = monitor
        monitor.start()
    }

    private fun unwatchDefaultNetwork() {
        networkMonitor?.stop()
        networkMonitor = null
    }

    /** Milliseconds since the device started, not counting sleep and unaffected by clock changes. */
    private fun uptimeMs(): Long = (NSProcessInfo.processInfo.systemUptime * 1000.0).toLong()

    /**
     * Start a fresh generation for the active host. The DshApp calls it when the app comes back from the background,
     * where iOS suspends the process and the socket goes with it; waiting for the old loop to notice can take a
     * while, and a new handshake is one round trip.
     *
     * Does nothing while disconnected, and nothing after [stopRetrying]: a relay that refused this device's
     * credential will refuse it again, and the Connect screen is already saying to pair again.
     */
    override fun reconnectIfNeeded() {
        val host = activeHost ?: return
        if (loop == null) return
        scope.launch(Dispatchers.Main) {
            if (activeHost !== host) return@launch
            loop?.stop()
            loop = null
            startLoop(host)
        }
    }

    override fun disconnect() {
        unwatchDefaultNetwork()
        loop?.stop()
        loop = null
        activeHost = null
        generation = null
        connectedApi = null
        _state.value = ConnectionUiState()
    }

    private companion object {
        /** The socket's own handshake clock; the loop abandons a generation at its own 3 s. */
        const val MUX_CONNECT_TIMEOUT_MS = 3_000L

        /** Room for a burst of host frames while a collector is busy, as Android's `ConnectionManager` has. */
        const val EVENT_BUFFER = 256
    }
}

/**
 * The iOS app's Connect and Pair controllers, the session store behind the connection, and what they were built from.
 *
 * [sessionStore] is the Android app's `SessionStore`, the same class, over [link] and the iOS halves of its ports
 * (IosSessionStore.kt). It follows the connection by itself: each time the link connects it reads the session list
 * and opens the session to land in, as it does on Android.
 *
 * [reportPair] hears the lines a script reads for the pairing flow (`DSH_PAIR_RESULT …`) and [reportProbe] the
 * probe verdicts (`DSH_PROBE …`); both are null outside a debug launch that asks for them.
 */
internal class IosApp(
    scope: CoroutineScope,
    reportPair: ((String) -> Unit)? = null,
    reportProbe: ((String) -> Unit)? = null,
) {
    private val sessions = KeychainSessionStore()
    private val relayTokens = KeychainRelayTokens()
    private val store = UserDefaultsConnectStore(sessions, relayTokens)
    private val clients = DarwinClients()
    val link = IosConnectionLink(store, sessions, relayTokens, clients)
    val controller = ConnectController(
        scope = scope,
        store = store,
        network = IosConnectNetwork(clients, sessions, relayTokens, reportProbe),
        link = link,
        sessions = IosHarnessSignIn(clients.shared, sessions),
        loopbackHarness = NoLoopbackHarness,
        // No "This phone" mode here: 127.0.0.1 is just an address (the simulator, a port forward).
        loopbackIsThisPhone = false,
    )
    val pair = PairController(scope = scope, ports = IosPairPorts(store, relayTokens, link, reportPair))
    private val storePlatform = IosStorePlatform()
    val sessionStore = SessionStore(storePlatform, link, UserDefaultsLastSessions())

    init {
        scope.launch { storePlatform.loadMessages() }
    }
}
