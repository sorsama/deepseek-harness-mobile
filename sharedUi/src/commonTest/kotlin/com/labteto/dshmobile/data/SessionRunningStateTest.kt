package com.labteto.dshmobile.data

import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.ConnectionUiState
import com.labteto.dshmobile.connection.HarnessConnection
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.core.session.SessionEventEnvelope
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.HostGeneration
import com.labteto.dshmobile.core.wire.MuxSocket
import com.labteto.dshmobile.core.wire.RemoteStreamMux
import com.labteto.dshmobile.core.wire.RpcHttpResponse
import com.labteto.dshmobile.core.wire.RpcTransport
import com.labteto.dshmobile.core.wire.WireJson
import com.labteto.dshmobile.core.wire.WsChannelSink
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import com.labteto.dshmobile.core.wire.dto.SessionListValue
import com.labteto.dshmobile.core.wire.dto.SessionSummary
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertFalse
import com.labteto.dshmobile.testing.assertNull
import com.labteto.dshmobile.testing.assertTrue
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.Source
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionRunningStateTest {

    @BeforeTest
    fun mainDispatcher() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // ------------------------------------------------------------------ snapshotRunningState
    @Test
    fun `snapshotRunningState reports false when latest turn boundary is turn end`() {
        val events = listOf(
            envelope("turn/start", seq = 2),
            envelope("assistant/message", seq = 3),
            envelope("turn/end", seq = 4),
        )
        assertEquals(false, snapshotRunningState(events, hasMore = false, activeAttemptStartedAfterSeq = null))
        assertEquals(false, snapshotRunningState(events, hasMore = true, activeAttemptStartedAfterSeq = null))
    }

    @Test
    fun `snapshotRunningState reports true when latest turn boundary is turn start`() {
        val events = listOf(
            envelope("turn/start", seq = 2),
            envelope("assistant/message", seq = 3),
        )
        assertEquals(true, snapshotRunningState(events, hasMore = false, activeAttemptStartedAfterSeq = null))
        assertEquals(true, snapshotRunningState(events, hasMore = true, activeAttemptStartedAfterSeq = null))
    }

    @Test
    fun `snapshotRunningState returns null for truncated window with no turn boundary or live attempt`() {
        val events = listOf(
            envelope("tool/call", seq = 200),
            envelope("tool/result", seq = 201),
        )
        assertNull(snapshotRunningState(events, hasMore = true, activeAttemptStartedAfterSeq = null))
        assertEquals(true, snapshotRunningState(events, hasMore = true, activeAttemptStartedAfterSeq = 201))
    }

    @Test
    fun `snapshotRunningState reports false for non-truncated window with no turns`() {
        assertEquals(false, snapshotRunningState(emptyList(), hasMore = false, activeAttemptStartedAfterSeq = null))
        assertEquals(false, snapshotRunningState(listOf(envelope("user/message", seq = 1)), hasMore = false, activeAttemptStartedAfterSeq = null))
    }

    @Test
    fun `snapshotRunningState treats turn end after active attempt start as settled`() {
        val events = listOf(
            envelope("turn/start", seq = 1),
            envelope("turn/end", seq = 5),
        )
        assertEquals(false, snapshotRunningState(events, hasMore = false, activeAttemptStartedAfterSeq = 2))
    }

    // ------------------------------------------------------------------ SessionStore end-to-end
    @Test
    fun `switching back to a completed work session clears stale streaming status and stop button`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.mux.setSnapshot(WORK_ID, RUNNING_SNAPSHOT)
            rig.mux.setSnapshot(OTHER_ID, IDLE_SNAPSHOT)
            rig.transport.setItems(
                SessionSummary(sessionId = WORK_ID, updatedAt = 2_000, running = true, blank = false),
                SessionSummary(sessionId = OTHER_ID, updatedAt = 1_000, running = false, blank = false),
            )

            rig.link.up()
            withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == WORK_ID && it.running }
            }
            assertTrue(
                "work session row must initially show streaming",
                rig.store.sessions.value.first { it.sessionId == WORK_ID }.running,
            )

            // Switch away while the work session is running.
            rig.store.openSession(OTHER_ID)
            withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == OTHER_ID }
            }

            // Work session finishes while away, and no `api-session/status` emit reaches the client.
            rig.mux.setSnapshot(WORK_ID, COMPLETED_SNAPSHOT)

            // Switch back: opening snapshot carries `turn/end` and must clear both UI surfaces.
            rig.store.openSession(WORK_ID)
            val reopened = withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == WORK_ID }
            }
            assertFalse("conversation.running must be false so the red stop button disappears", reopened!!.running)
            assertFalse(
                "sidebar session row must no longer show streaming",
                rig.store.sessions.value.first { it.sessionId == WORK_ID }.running,
            )
        }
    }

    @Test
    fun `refreshSessions clears stale cached running flag but keeps newer live push during in-flight list`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.mux.setSnapshot(WORK_ID, RUNNING_SNAPSHOT)
            rig.mux.setSnapshot(OTHER_ID, IDLE_SNAPSHOT)
            rig.transport.setItems(
                SessionSummary(sessionId = WORK_ID, updatedAt = 2_000, running = true, blank = false),
                SessionSummary(sessionId = OTHER_ID, updatedAt = 1_000, running = false, blank = false),
            )

            rig.link.up()
            withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == WORK_ID && it.running }
            }

            // Host now reports WORK_ID idle, even though no `api-session/status(false)` arrived.
            rig.transport.setItems(
                SessionSummary(sessionId = WORK_ID, updatedAt = 2_000, running = false, blank = false),
                SessionSummary(sessionId = OTHER_ID, updatedAt = 1_000, running = false, blank = false),
            )
            assertEquals(SessionListRefresh.Done, rig.store.refreshSessions())
            assertFalse(
                "refreshSessions must overwrite stale running=true from session/list",
                rig.store.sessions.value.first { it.sessionId == WORK_ID }.running,
            )
            assertFalse(
                "active conversation running state must update when refreshSessions flips it",
                rig.store.currentConversation.value!!.running,
            )

            // Now pause a list RPC returning running=false while a live `api-session/status(true)` lands.
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            rig.transport.gateNextList(entered, release)
            val refreshJob = async { rig.store.refreshSessions() }
            withTimeout(WAIT_MS) { entered.await() }

            rig.link.emitStatus(WORK_ID, running = true)
            withTimeout(WAIT_MS) {
                rig.store.sessions.first { rows -> rows.firstOrNull { it.sessionId == WORK_ID }?.running == true }
            }

            release.complete(Unit)
            assertEquals(SessionListRefresh.Done, refreshJob.await())
            assertTrue(
                "in-flight session/list must not clobber a newer live api-session/status update",
                rig.store.sessions.value.first { it.sessionId == WORK_ID }.running,
            )
        }
    }

    @Test
    fun `reconnecting clears stale running state from previous generation`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.mux.setSnapshot(WORK_ID, RUNNING_SNAPSHOT)
            rig.transport.setItems(
                SessionSummary(sessionId = WORK_ID, updatedAt = 2_000, running = true, blank = false),
            )
            rig.link.up(generationId = 1)
            withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == WORK_ID && it.running }
            }

            // Disconnect; session completes while disconnected; reconnect on generation 2.
            rig.link.down()
            rig.mux.setSnapshot(WORK_ID, TRUNCATED_NO_BOUNDARY_SNAPSHOT)
            rig.transport.setItems(
                SessionSummary(sessionId = WORK_ID, updatedAt = 2_000, running = false, blank = false),
            )
            rig.link.up(generationId = 2)

            withTimeout(WAIT_MS) {
                rig.store.sessions.first { rows -> rows.firstOrNull { it.sessionId == WORK_ID }?.running == false }
            }
            val conv = withTimeout(WAIT_MS) {
                rig.store.currentConversation.first { it?.sessionId == WORK_ID && !it.running }
            }
            assertFalse(conv!!.running)
        }
    }

    private fun envelope(type: String, seq: Long) = SessionEventEnvelope(
        type = type,
        seq = seq,
        time = seq * 100L,
        data = JsonObject(emptyMap()),
    )

    private class Rig {
        val mux = SessionMux()
        val transport = MutableListTransport()
        val link = Link(DshApiClient(transport), mux.mux)
        val store = SessionStore(Platform(), link, FixedLastSessions(WORK_ID))
    }

    private class MemoryStore : KeyValueStore {
        private val lock = SynchronizedObject()
        private val values = HashMap<String, String>()
        override fun getString(key: String): String? = synchronized(lock) { values[key] }
        override fun edit(changes: Map<String, String?>) = synchronized(lock) {
            changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
        }
    }

    private class Platform : StorePlatform {
        override val noCurrentGoalMessage = "No goal is set"
        override val migrationRequiredMessage = "Migration required"
        override val subagentReadOnlyMessage = "Read only"
        override val timeZoneId = "UTC"
        override val timeZoneOffsetSeconds = 0
        override val languageTag = "en-US"
        override val language = "en"
        override val appVersion = "0.0.0-test"
        override val pluginOperationStore: KeyValueStore = MemoryStore()
        override val composerDraftStore: KeyValueStore = MemoryStore()
        override fun log(message: String, throwable: Throwable?) = Unit
    }

    private class FixedLastSessions(private val remembered: String?) : LastSessionStore {
        override suspend fun lastSessionId(host: HostConfig): String? = remembered
        override suspend fun setLastSessionId(hostKey: String, sessionId: String) = Unit
    }

    private class MutableListTransport : RpcTransport {
        private val lock = SynchronizedObject()
        private var items: List<SessionSummary> = emptyList()
        private var gate: Pair<CompletableDeferred<Unit>, CompletableDeferred<Unit>>? = null

        fun setItems(vararg rows: SessionSummary) = synchronized(lock) {
            items = rows.toList()
        }

        fun gateNextList(entered: CompletableDeferred<Unit>, release: CompletableDeferred<Unit>) = synchronized(lock) {
            gate = entered to release
        }

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            val rpcId = WireJson.parseToJsonElement(body).jsonObject["rpcId"]
            val result = if (path.endsWith("/session/list")) {
                val pendingGate = synchronized(lock) { gate.also { gate = null } }
                val snapshot = synchronized(lock) { SessionListValue(items = items) }
                if (pendingGate != null) {
                    pendingGate.first.complete(Unit)
                    pendingGate.second.await()
                }
                """{"ok":true,"value":${WireJson.encodeToString(SessionListValue.serializer(), snapshot)}}"""
            } else {
                """{"ok":false,"error":{"code":"gateway/internal","message":"unregistered ${path.removePrefix("/api/")}","details":{}}}"""
            }
            return RpcHttpResponse(200, """{"type":"server-response","rpcId":$rpcId,"result":$result}""")
        }

        override suspend fun <T> download(path: String, consume: (String?, String?, Source) -> T): T = error("unused")

        override suspend fun upload(
            path: String,
            contentType: String,
            contentLength: Long,
            body: Source,
            onProgress: ((Long) -> Unit)?,
        ): RpcHttpResponse = error("unused")
    }

    private class SessionMux {
        private val lock = SynchronizedObject()
        private val snapshots = HashMap<String, String>()

        fun setSnapshot(sessionId: String, snapshotJson: String) = synchronized(lock) {
            snapshots[sessionId] = snapshotJson
        }

        val mux = RemoteStreamMux { sink -> Socket(sink) }.also { it.start() }

        private inner class Socket(private val sink: WsChannelSink) : MuxSocket {
            override fun start() = sink.onOpen()
            override fun close() = Unit
            override fun send(text: String): Boolean {
                val frame = WireJson.parseToJsonElement(text).jsonObject
                val streamId = frame["streamId"]?.jsonPrimitive?.content ?: return true
                if (frame["type"]?.jsonPrimitive?.content == "open" &&
                    frame["endpoint"]?.jsonPrimitive?.content == "session/follow"
                ) {
                    val sessionId = frame["payload"]?.jsonObject
                        ?.get("args")?.jsonObject
                        ?.get("request")?.jsonObject
                        ?.get("address")?.jsonObject
                        ?.get("sessionId")?.jsonPrimitive?.content ?: return true
                    val snapshot = synchronized(lock) { snapshots[sessionId] } ?: IDLE_SNAPSHOT
                    sink.onMessage("""{"type":"item","streamId":"$streamId","value":$snapshot}""")
                }
                return true
            }
        }
    }

    private class Link(private val api: DshApiClient, private val mux: RemoteStreamMux) : HarnessConnection {
        private val mutable = MutableStateFlow(ConnectionUiState())
        override val state: StateFlow<ConnectionUiState> = mutable.asStateFlow()
        override var generation: HostGeneration? = null
            private set
        override var connectedApi: DshApiClient? = null
            private set
        override val eventFrames = MutableSharedFlow<RemoteEventFrame>(extraBufferCapacity = 16)

        suspend fun up(generationId: Int = 1) {
            withTimeout(WAIT_MS) { mutable.subscriptionCount.first { it >= STORE_COLLECTORS } }
            withTimeout(WAIT_MS) { eventFrames.subscriptionCount.first { it >= 1 } }
            val description = HostDescription("/home/demo")
            generation = HostGeneration(description, "client-$generationId", mux)
            connectedApi = api
            mutable.value = ConnectionUiState(
                phase = ConnectionPhase.CONNECTED,
                host = HOST,
                description = description,
                hasConnected = true,
                connectedGeneration = generationId,
            )
        }

        fun down() {
            generation = null
            connectedApi = null
            mutable.value = mutable.value.copy(phase = ConnectionPhase.RECONNECTING)
        }

        suspend fun emitStatus(sessionId: String, running: Boolean) {
            eventFrames.emit(
                RemoteEventFrame.Emit(
                    event = "api-session/status",
                    args = listOf(JsonPrimitive(sessionId), JsonPrimitive(running)),
                ),
            )
        }

        override suspend fun connect(config: HostConfig) = Unit
        override fun disconnect() = Unit
        override fun reconnectIfNeeded() = Unit
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val STORE_COLLECTORS = 2
        const val WORK_ID = "work-1"
        const val OTHER_ID = "other-1"
        val HOST = HostConfig(id = "host-1", name = "demo", host = "127.0.0.1", port = 3190)

        const val IDLE_SNAPSHOT =
            """{"type":"snapshot","cursor":0,"records":[],"hasMore":false,"projections":{}}"""

        const val RUNNING_SNAPSHOT =
            """{"type":"snapshot","cursor":2,"records":[
                {"type":"event","event":{"type":"user/message","seq":1,"time":100,"data":{"id":"u1","content":[{"type":"text","text":"hello"}]}}},
                {"type":"event","event":{"type":"turn/start","seq":2,"time":200,"data":{"turn":1}}}
            ],"hasMore":false,"projections":{}}"""

        const val COMPLETED_SNAPSHOT =
            """{"type":"snapshot","cursor":4,"records":[
                {"type":"event","event":{"type":"user/message","seq":1,"time":100,"data":{"id":"u1","content":[{"type":"text","text":"hello"}]}}},
                {"type":"event","event":{"type":"turn/start","seq":2,"time":200,"data":{"turn":1}}},
                {"type":"event","event":{"type":"assistant/message","seq":3,"time":300,"data":{"id":"a1","turn":1,"step":1,"content":[{"type":"text","text":"done"}]}}},
                {"type":"event","event":{"type":"turn/end","seq":4,"time":400,"data":{"turn":1,"reason":{"kind":"completed"}}}}
            ],"hasMore":false,"projections":{}}"""

        const val TRUNCATED_NO_BOUNDARY_SNAPSHOT =
            """{"type":"snapshot","cursor":200,"records":[
                {"type":"event","event":{"type":"tool/result","seq":200,"time":500,"data":{"callId":"c1","content":[{"type":"text","text":"ok"}]}}}
            ],"hasMore":true,"projections":{}}"""
    }
}
