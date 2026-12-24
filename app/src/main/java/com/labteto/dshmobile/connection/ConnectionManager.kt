package com.labteto.dshmobile.connection

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.labteto.dshmobile.core.wire.ConnectionLoop
import com.labteto.dshmobile.core.wire.ConnectionState
import com.labteto.dshmobile.core.wire.DefaultNetworkWatch
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.core.wire.LoopConfig
import com.labteto.dshmobile.core.wire.GenerationFailure
import com.labteto.dshmobile.core.wire.HandshakeStep
import com.labteto.dshmobile.core.wire.LoopSinks
import com.labteto.dshmobile.ui.screens.connect.ConnectFailure
import com.labteto.dshmobile.core.wire.HostGeneration
import com.labteto.dshmobile.core.wire.RemoteStreamMux
import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import com.labteto.dshmobile.core.wire.TransportFailure
import com.labteto.dshmobile.core.wire.TransportFailures
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the live connection to one harness: the ConnectionLoop (readiness
 * handshake + reconnect/backoff), the foreground service binding for
 * background operation, and the UI state mirror. Single active host at a time.
 */
@Singleton
class ConnectionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clientFactory: HarnessClientFactory,
    private val hostsStore: HostsStore,
) : HarnessConnection {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(ConnectionUiState())
    override val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    private var loop: ConnectionLoop? = null
    private var api: DshApiClient? = null
    private var activeHost: HostConfig? = null

    /** Handshakes completed over the manager's life: each CONNECTED state is numbered (`connectedGeneration`). */
    private var generationsOpened = 0

    /**
     * The current generation, or null while disconnected.
     *
     * Screens need it for two things the unary client cannot give them: the mux, to open a
     * session journal or the control stream, and the `clientId` every waterfall answer has to
     * carry. It is replaced wholesale on each reconnect, so nothing may cache the mux out of it.
     */
    @Volatile
    override var generation: HostGeneration? = null
        private set

    /**
     * Host event frames (screens subscribe here).
     *
     * One flow now, where there were two: 0.1.2 delivers notifications and pending waterfalls
     * on the single `$events` stream, and the mux/host split it replaced no longer exists.
     *
     * Nothing here is replayed after a reconnect. State that must survive one has to come from
     * a query or a stream baseline instead — an `emit` that arrives while disconnected is gone.
     */
    override val eventFrames = kotlinx.coroutines.flow.MutableSharedFlow<RemoteEventFrame>(extraBufferCapacity = 256)

    private val sinks = object : LoopSinks {
        override fun onEventFrame(frame: RemoteEventFrame) {
            eventFrames.tryEmit(frame)
        }

        override fun onConnected(generation: HostGeneration) {
            connectedAt = openingSince
            this@ConnectionManager.generation = generation
            val host = activeHost
            if (host != null) scope.launch { hostsStore.touchHost(host.id) }
            // Numbered, so a reconnect is a new value even to a collector that missed the drop before it: the
            // state is otherwise equal to the last generation's (see ConnectionUiState.connectedGeneration).
            generationsOpened += 1
            _state.value = ConnectionUiState(
                phase = ConnectionPhase.CONNECTED,
                host = activeHost,
                description = generation.description,
                stage = ConnectStage.Connected,
                failure = null,
                attempts = 0,
                hasConnected = true,
                connectedGeneration = generationsOpened,
            )
            maybeStartService()
        }

        override fun onStateChange(state: ConnectionState) {
            val current = _state.value
            val phase = when {
                state == ConnectionState.CONNECTED -> ConnectionPhase.CONNECTED
                // The loop opens every generation the same way, but the first one is not a
                // *re*connect — calling it that is what let a never-connected attempt look like a
                // healthy session dropping, and hid it from the connect screen entirely.
                current.hasConnected -> ConnectionPhase.RECONNECTING
                else -> ConnectionPhase.CONNECTING
            }
            // Note: does not clear `failure`. The loop emits this on every retry, so clearing here
            // would erase the explanation a fraction of a second after showing it.
            _state.value = current.copy(phase = phase)
        }

        override fun onHandshakeStep(step: HandshakeStep) {
            if (step == HandshakeStep.OPENING_MUX) openingSince = SystemClock.elapsedRealtime()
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

    override val connectedApi: DshApiClient? get() = api

    /**
     * Start driving [config]. Progress and failure arrive through [state], not a callback.
     *
     * There used to be a 2500ms timer here that reported failure if the phase was still CONNECTING.
     * It could never fire: the loop's first act is to publish RECONNECTING, so the phase had always
     * moved on by the time the timer checked. The result was a Connect button that stayed disabled
     * forever with nothing on screen. The loop now reports each failed generation directly, which
     * is both sooner and specific.
     */
    override suspend fun connect(config: HostConfig) {
        disconnect()
        activeHost = config
        _state.value = ConnectionUiState(
            phase = ConnectionPhase.CONNECTING,
            host = config,
            stage = ConnectStage.OpeningStreams,
        )
        api = clientFactory.clientFor(config)
        val loop = ConnectionLoop(muxFactory(config), sinks, LoopConfig())
        this.loop = loop
        loop.start()
        watchDefaultNetwork(config)
        hostsStore.upsertHost(config)
    }

    override fun disconnect() {
        unwatchDefaultNetwork()
        loop?.stop()
        loop = null
        api = null
        generation = null
        activeHost = null
        stopService()
        _state.value = ConnectionUiState()
    }

    override fun reconnectIfNeeded() {
        val host = activeHost ?: return
        loop?.stop()
        scope.launch {
            // Rebuilding through the factory rather than reusing `api` blindly: a relay token can be
            // rotated or dropped while the app is backgrounded, and the credential is baked into the
            // client at construction. This is the path [KeepAliveWorker] takes, which is exactly
            // when that is most likely to have happened.
            api = clientFactory.clientFor(host)
            loop = ConnectionLoop(muxFactory(host), sinks, LoopConfig()).also { it.start() }
            watchDefaultNetwork(host)
        }
    }

    /** The registered default-network callback, while a connection to a non-loopback host is wanted. */
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var networkWatch: DefaultNetworkWatch? = null

    /**
     * `elapsedRealtime` when the current generation started opening its socket. A socket opened after
     * the default network changed is bound to the new network; one opened before it is not, even if
     * its handshake finished later.
     */
    @Volatile
    private var connectedAt = 0L

    @Volatile
    private var openingSince = 0L

    /**
     * Reconnect as soon as the phone's default network changes (Wi-Fi to mobile data and back).
     *
     * Without this a quick switch cost two drops: the socket died with the old network, the loop
     * reconnected after its backoff over whatever network was default at that instant, and when the
     * preferred network came back the system kept the other one lingering for 30 s and then killed
     * the socket on it a second time, mid-turn. Reconnecting on the change itself moves the socket to
     * the new network once, with the backoff reset.
     *
     * Skipped for a harness on this phone: a loopback socket does not ride any network.
     */
    private fun watchDefaultNetwork(host: HostConfig) {
        unwatchDefaultNetwork()
        if (isOnThisPhone(host)) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
        val watch = DefaultNetworkWatch(scope, clock = SystemClock::elapsedRealtime) { changedAt ->
            // A generation whose socket was opened after the change rides the new default network
            // already (the loop often gets there first when the old network died outright), so
            // dropping it would only cost a second reconnect.
            if (_state.value.phase == ConnectionPhase.CONNECTED && connectedAt >= changedAt) {
                android.util.Log.i(TAG, "default network changed; the connection already uses it")
            } else {
                android.util.Log.i(TAG, "default network changed; reconnecting now")
                loop?.reconnectNow()
            }
        }
        // Default-network callbacks arrive one at a time on the system's connectivity thread, which is
        // what DefaultNetworkWatch needs. Capability and link-property updates are not overridden: a
        // network gaining or losing "validated" is not a reason to drop a working socket.
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = watch.onAvailable(network.toString())

            override fun onLost(network: Network) = watch.onLost(network.toString())
        }
        try {
            connectivity.registerDefaultNetworkCallback(callback)
        } catch (e: RuntimeException) {
            // Android caps callbacks per app (TooManyRequestsException) and a refused registration must
            // not stop the connection; the loop still reconnects on its own, only later.
            android.util.Log.w(TAG, "default network callback refused: ${e.javaClass.simpleName}")
            return
        }
        networkCallback = callback
        networkWatch = watch
    }

    private fun unwatchDefaultNetwork() {
        networkWatch?.cancel()
        networkWatch = null
        val callback = networkCallback ?: return
        networkCallback = null
        runCatching { context.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback) }
    }

    private fun isOnThisPhone(host: HostConfig): Boolean =
        host.isLoopback || host.host.trim('[', ']').lowercase() in LOOPBACK_NAMES

    /**
     * A per-generation mux builder for [host].
     *
     * The loop calls this once per attempt and owns the socket's lifetime, so the credential is
     * re-read on every reconnect rather than baked in once. That matters for the same reason
     * [reconnectIfNeeded] rebuilds its client: a relay token can rotate while the app is
     * backgrounded, and a socket built with the old one is refused at the upgrade.
     */
    private fun muxFactory(host: HostConfig): () -> RemoteStreamMux = {
        kotlinx.coroutines.runBlocking { clientFactory.muxFor(host) }
    }

    /**
     * Whether this failure means retrying is pointless against [host].
     *
     * The relay answers 403 for a missing, expired or revoked credential, and none of those come
     * back on their own — the client integration contract says so outright: "prompt to pair again,
     * do not retry with backoff". A changed certificate is the same kind of fact. The loop's default
     * is to retry forever, which against a relay that revoked this device is a request every few
     * seconds until the app is killed.
     */
    private fun isTerminalForRelay(host: HostConfig, failure: GenerationFailure): Boolean {
        if (!host.isRelay) return false
        val kind = when (failure) {
            is GenerationFailure.MuxFailed -> failure.kind
            is GenerationFailure.ReadyFailed -> TransportFailures.of(failure.error)
            is GenerationFailure.MuxTimedOut -> null
        }
        // UNAUTHENTICATED is terminal for a different reason. Behind a relay it is the harness
        // refusing the relay's own request, not this device's credential — but nothing the phone
        // retries will make the relay sign in; that takes a relay fixed on its own computer.
        return kind == TransportFailure.TRUST_FENCE ||
            kind == TransportFailure.CERTIFICATE_PIN ||
            kind == TransportFailure.UNAUTHENTICATED
    }

    /**
     * Stop the loop but keep the failure on screen.
     *
     * Not [disconnect]: that resets the whole state object, which would wipe the very explanation
     * the user needs in order to know that pairing again is the fix.
     */
    private fun stopRetrying() {
        unwatchDefaultNetwork()
        loop?.stop()
        loop = null
        _state.value = _state.value.copy(
            phase = ConnectionPhase.DISCONNECTED,
            // Back to Idle, not left on whatever handshake step the last generation died at. The
            // connect screen derives "still connecting" from the stage, so a stage frozen mid-
            // handshake leaves the Connect button disabled with a spinner that will never finish —
            // which is precisely the failure this screen already learned once.
            stage = ConnectStage.Idle,
            attempts = 0,
        )
    }

    /** The person wants the connection kept in the background and one is open (or reopening). */
    @Volatile
    private var serviceWanted = false

    private val startedActivities = StartedActivities(context) {
        // Off the main thread: the start is a binder call.
        scope.launch { serviceStarter.onAppVisible() }
    }

    /**
     * How [ConnectionService] is asked for, by the same rules as the built-in harness's service
     * (#110): `startService` while the app is on screen, so no foreground clock runs against a busy
     * main thread; `startForegroundService` otherwise; a refusal (Android 12+ refuses most
     * background starts) is not a crash but a request made again when the app is next visible. The connection itself
     * never depended on the service, only its protection from being killed.
     *
     * `onConnected` runs on every reconnect, including ones in the background (a network change, the
     * periodic job), which is where the old `startForegroundService` call could throw.
     */
    internal val serviceStarter: com.labteto.dshmobile.runtime.RuntimeServiceStarter =
        com.labteto.dshmobile.runtime.RuntimeServiceStarter(object : com.labteto.dshmobile.runtime.RuntimeServiceStarter.Platform {
            override val appVisible: Boolean get() = startedActivities.visible

            override fun wanted(): Boolean = serviceWanted && activeHost != null

            override fun startService(): Boolean = launchService(foreground = false)

            override fun startForegroundService(): Boolean = launchService(foreground = true)
        })

    /** Whether the service still has a connection to cover; the service asks when the system restarts it. */
    internal fun serviceStillWanted(): Boolean = serviceWanted && activeHost != null

    private fun maybeStartService() {
        val settings = runBlockingRead { hostsStore.settingsOnce() }
        syncBackgroundService(settings.keepConnectedInBackground)
    }

    /**
     * Align the foreground keep-alive service with [enabled] right away while connected, so
     * flipping "Keep connected in background" in the Remote panel or Settings takes effect without
     * waiting for the next reconnect.
     */
    fun syncBackgroundService(enabled: Boolean) {
        if (enabled && activeHost != null) {
            serviceWanted = true
            serviceStarter.ensureStarted()
        } else {
            stopService()
        }
    }

    private fun launchService(foreground: Boolean): Boolean {
        val intent = Intent(context, ConnectionService::class.java)
        return serviceStartAccepted(onRefused = { android.util.Log.w("ConnectionService", "service start refused: ${it.javaClass.simpleName}") }) {
            if (foreground) ContextCompat.startForegroundService(context, intent) else context.startService(intent)
        }
    }

    private fun stopService() {
        serviceWanted = false
        context.stopService(Intent(context, ConnectionService::class.java))
    }

    private fun <T> runBlockingRead(block: suspend () -> T): T =
        kotlinx.coroutines.runBlocking { block() }

    private companion object {
        const val TAG = "ConnectionManager"

        /** Host names that reach this phone itself, so no network change can affect them. */
        val LOOPBACK_NAMES = setOf("127.0.0.1", "localhost", "::1")
    }
}
