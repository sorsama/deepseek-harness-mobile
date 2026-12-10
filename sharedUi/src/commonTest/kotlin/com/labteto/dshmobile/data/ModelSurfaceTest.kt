package com.labteto.dshmobile.data

import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.ConnectionUiState
import com.labteto.dshmobile.connection.HarnessConnection
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.HostGeneration
import com.labteto.dshmobile.core.wire.MuxSocket
import com.labteto.dshmobile.core.wire.RemoteStreamMux
import com.labteto.dshmobile.core.wire.RpcHttpResponse
import com.labteto.dshmobile.core.wire.RpcTransport
import com.labteto.dshmobile.core.wire.RpcTransportException
import com.labteto.dshmobile.core.wire.WireJson
import com.labteto.dshmobile.core.wire.dto.HostDescription
import com.labteto.dshmobile.core.wire.dto.ModelSelection
import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import com.labteto.dshmobile.core.wire.dto.SessionListValue
import com.labteto.dshmobile.core.wire.dto.SessionSummary
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertNotNull
import com.labteto.dshmobile.testing.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/**
 * The model surface on a host that moved its catalog: harness 0.2.3-alpha.4 answers
 * `models/catalog` and answers HTTP 404 to `session/modelCatalog` (see `ModelCatalogPathTest`).
 *
 * This is the store the chat's title block reads. While the catalog is absent its model line is a
 * shimmering placeholder and the picker says only that it is loading; against such a host the
 * catalog never arrived, so both stayed that way for as long as the chat was open, although the
 * chat itself worked. The answers below are the captured ones: the catalog and the switch result
 * are what an isolated `dsh web` on 0.2.3-alpha.4 sent.
 *
 * Run against the real [SessionStore] over a fake carrier. The store works on its own threads, so
 * these tests wait in real time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ModelSurfaceTest {

    @BeforeTest
    fun mainDispatcher() {
        // The store binds its quota repository on the main dispatcher, which a unit test does not have.
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the model surface arrives on a host that serves the catalog from models catalog`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.link.up()
            withTimeout(WAIT_MS) { rig.store.currentSessionId.first { it != null } }

            val models = withTimeoutOrNull(WAIT_MS) { rig.store.models.first { it != null } }
            assertNotNull("the model line shimmered forever: the catalog never arrived", models)
            assertEquals(ModelSelection("deepseek-official", "deepseek-flash"), models!!.current)
            assertTrue(models.routable)
            assertEquals(listOf("deepseek-flash", "deepseek-v4-pro"), models.groups.single().models.map { it.id })
            assertTrue("the catalog was not read from the host's Remote", rig.host.asked("/api/models/catalog"))
            assertTrue("the Remote the host dropped was asked anyway", !rig.host.asked("/api/session/modelCatalog"))
        }
    }

    @Test
    fun `a model switch on such a host reaches session selectModel and the catalog is read again`() = runTest {
        val rig = Rig()
        withContext(Dispatchers.Default) {
            rig.link.up()
            withTimeout(WAIT_MS) { rig.store.currentSessionId.first { it != null } }
            withTimeout(WAIT_MS) { rig.store.models.first { it != null } }

            val outcome = rig.store.selectModel("deepseek-official", "deepseek-v4-pro", report = false)

            assertTrue("the switch was refused: $outcome", outcome is ActionOutcome.Done)
            val request = rig.host.requestTo("/api/session/selectModel").getValue("payload").jsonObject.getValue("args").jsonObject.getValue("request").jsonObject
            assertEquals(SESSION, request.string("sessionId"))
            assertEquals("deepseek-official", request.string("provider"))
            assertEquals("deepseek-v4-pro", request.string("model"))
            assertEquals("the catalog is read again after a switch", 2, rig.host.count("/api/models/catalog"))
        }
    }

    // ------------------------------------------------------------------ fakes

    private class MemoryStore : KeyValueStore {
        private val values = HashMap<String, String>()
        override fun getString(key: String): String? = values[key]
        override fun edit(changes: Map<String, String?>) {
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

    private class RememberedSession : LastSessionStore {
        override suspend fun lastSessionId(host: HostConfig): String? = SESSION
        override suspend fun setLastSessionId(hostKey: String, sessionId: String) = Unit
    }

    /**
     * A harness 0.2.3-alpha.4 on the other side of the carrier. It lists one session, serves the
     * catalog from `models/catalog`, switches a session's model through `session/selectModel`, and
     * answers 404 to the catalog's former path. Every other call is one it does not serve.
     */
    private class Alpha4Host : RpcTransport {
        private val requests = LinkedHashMap<String, Int>()

        fun asked(path: String): Boolean = (requests[path] ?: 0) > 0
        fun count(path: String): Int = requests[path] ?: 0
        fun requestTo(path: String): JsonObject = bodies.getValue(path).last()

        private val bodies = LinkedHashMap<String, MutableList<JsonObject>>()

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            requests[path] = (requests[path] ?: 0) + 1
            val envelope = WireJson.parseToJsonElement(body).jsonObject
            bodies.getOrPut(path) { ArrayList() }.add(envelope)
            val rpcId = envelope.getValue("rpcId")
            val result = when (path) {
                "/api/session/list" -> """{"ok":true,"value":${WireJson.encodeToString(SessionListValue.serializer(), LIST)}}"""
                "/api/models/catalog" -> CATALOG
                "/api/session/selectModel" -> """{"ok":true,"value":{"selected":{"provider":"deepseek-official","model":"deepseek-v4-pro"}}}"""
                "/api/session/modelCatalog" -> throw RpcTransportException(404, "HTTP 404: not found")
                else -> """{"ok":false,"error":{"code":"gateway/internal","message":"unregistered ${path.removePrefix("/api/")}","details":{}}}"""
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

        companion object {
            /** `models/catalog` on an isolated harness 0.2.3-alpha.4 (captured `result` slot; each model's reasoning tiers are left out here). */
            val CATALOG = """{"ok":true,"value":{"default":{"provider":"deepseek-official","model":"deepseek-flash"},"routableProviders":["deepseek-official"],"groups":[{"id":"deepseek-official","name":"DeepSeek API","models":[{"id":"deepseek-flash","name":"DeepSeek-V4.1-Flash"},{"id":"deepseek-v4-pro","name":"DeepSeek-V4-Pro"}]}],"failures":[]}}"""
        }
    }

    /** A mux whose streams never answer. */
    private class QuietMux {
        val mux = RemoteStreamMux { sink ->
            object : MuxSocket {
                override fun start() = sink.onOpen()
                override fun close() = Unit
                override fun send(text: String): Boolean = true
            }
        }.also { it.start() }
    }

    private class Link(private val api: DshApiClient, private val mux: RemoteStreamMux) : HarnessConnection {
        private val mutable = MutableStateFlow(ConnectionUiState())
        override val state: StateFlow<ConnectionUiState> = mutable.asStateFlow()
        override var generation: HostGeneration? = null
            private set
        override var connectedApi: DshApiClient? = null
            private set
        override val eventFrames = MutableSharedFlow<RemoteEventFrame>()

        /** The handshake completed, as the real links publish when the ready frame arrives. */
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

    private class Rig {
        val host = Alpha4Host()
        val mux = QuietMux()
        val link = Link(DshApiClient(host), mux.mux)
        val store = SessionStore(Platform(), link, RememberedSession())
    }

    private companion object {
        const val WAIT_MS = 10_000L
        const val STORE_COLLECTORS = 2
        const val SESSION = "demo-03"
        val HOST = HostConfig(id = "host-1", name = "demo", host = "127.0.0.1", port = 3190)
        val LIST = SessionListValue(items = listOf(SessionSummary(sessionId = SESSION, updatedAt = 2_000, running = false, blank = false)))
        fun JsonObject.string(name: String): String = getValue(name).jsonPrimitive.content
    }
}
