package com.labteto.dshmobile.data

import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.ConnectionUiState
import com.labteto.dshmobile.connection.HarnessConnection
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.HostGeneration
import com.labteto.dshmobile.core.wire.MuxSocket
import com.labteto.dshmobile.core.wire.RemoteStreamMux
import com.labteto.dshmobile.core.wire.WsChannelSink
import com.labteto.dshmobile.core.wire.RpcHttpResponse
import com.labteto.dshmobile.core.wire.RpcTransport
import com.labteto.dshmobile.core.wire.WireJson
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import com.labteto.dshmobile.core.wire.dto.SessionListValue
import com.labteto.dshmobile.core.wire.dto.SessionSummary
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertNotNull
import com.labteto.dshmobile.testing.assertNull
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.Source
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubagentTranscriptTest {

    @BeforeTest
    fun mainDispatcher() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `closing an opened subagent transcript cancels its stream and clears conversation state`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.link.up()
            withTimeout(WAIT_MS) { rig.store.currentSessionId.first { it == PARENT_ID } }
            withTimeout(WAIT_MS) { rig.store.subagents.first { it.isNotEmpty() } }

            rig.store.openSubagentTranscript(CHILD_ID)
            val opened = withTimeout(WAIT_MS) { rig.store.subagentConversation.first { it != null } }
            assertEquals(CHILD_ID, opened?.sessionId)
            assertEquals("continuable", rig.store.subagentMode.value)
            assertEquals(listOf(CHILD_ID), rig.mux.awaitActiveChildStreams(listOf(CHILD_ID)))

            rig.store.closeSubagentTranscript()
            assertNull("closing must clear subagentConversation so the card collapses", rig.store.subagentConversation.value)
            assertNull("closing must clear subagentMode", rig.store.subagentMode.value)
            assertEquals(emptyList<String>(), rig.mux.awaitActiveChildStreams(emptyList()))

            rig.store.openSubagentTranscript(CHILD_ID)
            val reopened = withTimeout(WAIT_MS) { rig.store.subagentConversation.first { it != null } }
            assertNotNull(reopened)
            assertEquals(CHILD_ID, reopened?.sessionId)
        }
    }

    private class Rig {
        val lastSessions = FixedLastSessions(PARENT_ID)
        val mux = SubagentMux()
        val link = Link(DshApiClient(ListTransport()), mux.mux)
        val store = SessionStore(Platform(), link, lastSessions)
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

    private class ListTransport : RpcTransport {
        override suspend fun post(path: String, body: String): RpcHttpResponse {
            val rpcId = WireJson.parseToJsonElement(body).jsonObject["rpcId"]
            val result = if (path.endsWith("/session/list")) {
                """{"ok":true,"value":${WireJson.encodeToString(SessionListValue.serializer(), LIST)}}"""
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

    private class SubagentMux {
        private val lock = SynchronizedObject()
        private val activeChildStreams = LinkedHashMap<String, String>()

        val mux = RemoteStreamMux { sink ->
            Socket(sink)
        }.also { it.start() }

        private inner class Socket(private val sink: WsChannelSink) : MuxSocket {
            override fun start() = sink.onOpen()

            override fun close() = Unit

            override fun send(text: String): Boolean {
                val frame = WireJson.parseToJsonElement(text).jsonObject
                val streamId = frame["streamId"]?.jsonPrimitive?.content ?: return true
                when (frame["type"]?.jsonPrimitive?.content) {
                    "open" -> if (frame["endpoint"]?.jsonPrimitive?.content == "session/follow") {
                        val address = frame["payload"]?.jsonObject
                            ?.get("args")?.jsonObject
                            ?.get("request")?.jsonObject
                            ?.get("address")?.jsonObject
                        val childId = address?.get("childSessionId")?.jsonPrimitive?.content
                        if (childId != null) {
                            synchronized(lock) { activeChildStreams[streamId] = childId }
                            sink.onMessage(
                                """{"type":"item","streamId":"$streamId","value":{"type":"snapshot","cursor":1,"records":[],"hasMore":false,"projections":{}}}""",
                            )
                        } else {
                            sink.onMessage(
                                """{"type":"item","streamId":"$streamId","value":{"type":"snapshot","cursor":1,"records":[],"hasMore":false,"projections":{"values":{"subagentCatalog":[{"id":"$CHILD_ID","mode":"continuable","label":"Worker"}]}}}}""",
                            )
                        }
                    }
                    "cancel" -> synchronized(lock) { activeChildStreams.remove(streamId) }
                }
                return true
            }
        }

        suspend fun awaitActiveChildStreams(expected: List<String>): List<String> {
            fun now() = synchronized(lock) { activeChildStreams.values.toList() }
            withTimeoutOrNull(WAIT_MS) {
                while (now() != expected) delay(POLL_MS)
            }
            return now()
        }
    }

    private class Link(private val api: DshApiClient, private val mux: RemoteStreamMux) : HarnessConnection {
        private val mutable = MutableStateFlow(ConnectionUiState())
        override val state: StateFlow<ConnectionUiState> = mutable.asStateFlow()
        override var generation: HostGeneration? = null
            private set
        override var connectedApi: DshApiClient? = null
            private set
        override val eventFrames = MutableSharedFlow<RemoteEventFrame>()

        suspend fun up() {
            withTimeout(WAIT_MS) { mutable.subscriptionCount.first { it >= STORE_COLLECTORS } }
            val description = HostDescription("/home/demo")
            generation = HostGeneration(description, "client-1", mux)
            connectedApi = api
            mutable.value = ConnectionUiState(
                phase = ConnectionPhase.CONNECTED,
                host = HOST,
                description = description,
                hasConnected = true,
                connectedGeneration = 1,
            )
        }

        override suspend fun connect(config: HostConfig) = Unit
        override fun disconnect() = Unit
        override fun reconnectIfNeeded() = Unit
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val POLL_MS = 20L
        const val STORE_COLLECTORS = 2
        const val PARENT_ID = "parent-1"
        const val CHILD_ID = "child-1"
        val HOST = HostConfig(id = "host-1", name = "demo", host = "127.0.0.1", port = 3190)
        val LIST = SessionListValue(
            items = listOf(
                SessionSummary(sessionId = PARENT_ID, updatedAt = 2_000, running = false, blank = false),
            ),
        )
    }
}
