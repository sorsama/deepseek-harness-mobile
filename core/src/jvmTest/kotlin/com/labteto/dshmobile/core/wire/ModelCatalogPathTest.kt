package com.labteto.dshmobile.core.wire

import com.labteto.dshmobile.core.settings.SettingsFixtures
import com.labteto.dshmobile.core.wire.dto.ModelSelection
import kotlinx.coroutines.test.runTest
import kotlinx.io.Source
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Where the model catalog lives, answered by the host rather than assumed.
 *
 * Harness 0.2.3-alpha.4 moved the catalog from the Session controller to a Model controller: the
 * Remote is `models/catalog` there, and `session/modelCatalog` is gone. Gone means the gateway
 * claims no route for it and the carrier answers HTTP 404 `not found`. Through 0.2.2 the opposite
 * holds: `session/modelCatalog` serves and `models/catalog` is the one nobody claims.
 *
 * The protocol carries no version, so the client asks the new path and takes the old one only when
 * the host says the new one does not exist. Any other answer is the host's own verdict on the
 * request and is returned as it came: a 401 or 403 is about the caller, a failed connection or an
 * unreadable value is a fault, and none of them gets better by asking a second path.
 *
 * The two catalog bodies are real. [ALPHA4_CATALOG] is the `result` slot of what an isolated
 * `dsh web` on harness 0.2.3-alpha.4 answered to `POST /api/models/catalog` (captured 2026-12-10,
 * a throwaway DSH_HOME, one fake provider key). The older host's is the repository's own capture of
 * `session/modelCatalog` on 0.2.1-rc.2 ([SettingsFixtures.MODEL_CATALOG]). The two differ only in
 * the provider's display name, which is what makes one decoder serve both.
 */
class ModelCatalogPathTest {

    /** `models/catalog` on harness 0.2.3-alpha.4 (captured; the `result` slot, as the wire carries it). */
    private val alpha4Catalog = """{"ok":true,"value":{"default":{"provider":"deepseek-official","model":"deepseek-flash"},"routableProviders":["deepseek-official"],"groups":[{"id":"deepseek-official","name":"DeepSeek API","models":[{"id":"deepseek-flash","name":"DeepSeek-V4.1-Flash","reasoning":{"efforts":[{"id":"off","name":"Off","description":"Use for simple tasks that do not need reasoning."},{"id":"low","name":"Low","description":"Prefer for routine or latency-sensitive tasks."},{"id":"high","name":"High","description":"The default balance for most tasks."},{"id":"max","name":"Max","description":"Reserve for the hardest quality-first tasks."}],"defaultEffort":"high"}},{"id":"deepseek-v4-pro","name":"DeepSeek-V4-Pro","description":"Stronger agentic coding, knowledge, and difficult reasoning; suited to complex or quality-critical tasks at higher cost.","reasoning":{"efforts":[{"id":"off","name":"Off","description":"Use for simple tasks that do not need reasoning."},{"id":"low","name":"Low","description":"Prefer for routine or latency-sensitive tasks."},{"id":"high","name":"High","description":"The default balance for most tasks."},{"id":"max","name":"Max","description":"Reserve for the hardest quality-first tasks."}],"defaultEffort":"high"}}]}],"failures":[]}}"""

    /** What the carrier sends when no gateway route claims a path: an HTTP 404 with that plain-text body. */
    private fun notFound(): Nothing = throw RpcTransportException(404, "HTTP 404: not found")

    /** The envelope the gateway answers when its own bookkeeping says a Remote is not exported. */
    private fun missingMethod(rpcId: String, code: String) = ok(rpcId, """{"ok":false,"error":{"code":"$code","message":"no active Remote method exports this endpoint","details":{"endpoint":"models/catalog"}}}""")

    private fun ok(rpcId: String, result: String) = RpcHttpResponse(200, """{"type":"server-response","rpcId":"$rpcId","result":$result}""", "application/json")

    private fun rpcId(body: String): String = WireJson.parseToJsonElement(body).jsonObject.getValue("rpcId").jsonPrimitive.content

    /** One host on the other side of the carrier: each path has its own answer, and every request is recorded. */
    private class Host(private val answers: Map<String, (body: String) -> RpcHttpResponse>) : RpcTransport {
        val paths = ArrayList<String>()
        val bodies = ArrayList<String>()

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            paths += path
            bodies += body
            return answers.getValue(path)(body)
        }

        override suspend fun <T> download(path: String, consume: (String?, String?, Source) -> T): T = error("unused")
        override suspend fun upload(path: String, contentType: String, contentLength: Long, body: Source, onProgress: ((Long) -> Unit)?): RpcHttpResponse = error("unused")

        fun envelope(path: String): JsonObject = WireJson.parseToJsonElement(bodies[paths.indexOf(path)]).jsonObject
    }

    @Test fun `reachability prefers desktopFiles canOpen on harness 0-3`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { body -> ok(rpcId(body), """{"ok":true,"value":false}""") },
            "/api/session/canOpenWorkspacePath" to { notFound() },
        ))
        assertEquals(RpcResult.Ok(Unit), DshApiClient(host).probeHarness())
        assertEquals(listOf("/api/desktopFiles/canOpen"), host.paths)
    }

    @Test fun `reachability falls back to session canOpenWorkspacePath on harness 0-2`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { notFound() },
            "/api/session/canOpenWorkspacePath" to { body -> ok(rpcId(body), """{"ok":true,"value":true}""") },
        ))
        assertEquals(RpcResult.Ok(Unit), DshApiClient(host).probeHarness())
        assertEquals(listOf("/api/desktopFiles/canOpen", "/api/session/canOpenWorkspacePath"), host.paths)
    }

    @Test fun `reachability falls back to session list when neither desktop opener is exported`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { notFound() },
            "/api/session/canOpenWorkspacePath" to { notFound() },
            "/api/session/list" to { body -> ok(rpcId(body), """{"ok":true,"value":{"items":[]}}""") },
        ))
        assertEquals(RpcResult.Ok(Unit), DshApiClient(host).probeHarness())
        assertEquals(
            listOf("/api/desktopFiles/canOpen", "/api/session/canOpenWorkspacePath", "/api/session/list"),
            host.paths,
        )
    }

    @Test fun `a refused probe never falls back to legacy or session endpoints`() = runTest {
        val host = Host(mapOf("/api/desktopFiles/canOpen" to { throw RpcTransportException(401, "HTTP 401: Unauthorized") }))
        assertEquals("unauthenticated", (DshApiClient(host).probeHarness() as RpcResult.Err).error.code)
        assertEquals(listOf("/api/desktopFiles/canOpen"), host.paths)
    }

    @Test fun `a 0-2-3 host serves the catalog from models catalog`() = runTest {
        val host = Host(mapOf(
            "/api/models/catalog" to { body -> ok(rpcId(body), alpha4Catalog) },
            "/api/session/modelCatalog" to { notFound() },
        ))

        val result = DshApiClient(host).modelCatalog()

        val catalog = (result as RpcResult.Ok).value
        assertEquals(ModelSelection("deepseek-official", "deepseek-flash"), catalog.default)
        assertEquals(listOf("deepseek-official"), catalog.routableProviders)
        assertEquals(listOf("deepseek-flash", "deepseek-v4-pro"), catalog.groups.single().models.map { it.id })
        assertEquals("DeepSeek API", catalog.groups.single().name)
        assertTrue(catalog.failures.isEmpty())
        // The host has the new Remote, so the one it dropped is never asked for.
        assertEquals(listOf("/api/models/catalog"), host.paths)
        assertEquals("client-request", host.envelope("/api/models/catalog").string("type"))
        assertEquals("models/catalog", host.envelope("/api/models/catalog").string("method"))
        assertEquals(WireJson.parseToJsonElement("{}"), host.envelope("/api/models/catalog").getValue("payload").jsonObject.getValue("args"))
    }

    /** One string member of an envelope. */
    private fun JsonObject.string(name: String): String = getValue(name).jsonPrimitive.content

    @Test fun `an older host without models catalog is asked for session model catalog`() = runTest {
        val host = Host(mapOf(
            "/api/models/catalog" to { notFound() },
            "/api/session/modelCatalog" to { body -> ok(rpcId(body), SettingsFixtures.MODEL_CATALOG) },
        ))

        val result = DshApiClient(host).modelCatalog()

        val catalog = (result as RpcResult.Ok).value
        assertEquals(ModelSelection("deepseek-official", "deepseek-flash"), catalog.default)
        assertEquals(listOf("deepseek-official"), catalog.routableProviders)
        assertEquals(listOf("deepseek-flash", "deepseek-v4-pro"), catalog.groups.single().models.map { it.id })
        assertEquals(listOf("/api/models/catalog", "/api/session/modelCatalog"), host.paths)
        assertEquals("session/modelCatalog", host.envelope("/api/session/modelCatalog").string("method"))
        assertEquals(WireJson.parseToJsonElement("{}"), host.envelope("/api/session/modelCatalog").getValue("payload").jsonObject.getValue("args"))
    }

    @Test fun `a gateway that reports the new method missing in its envelope sends the client to the old one`() = runTest {
        for (code in listOf("gateway/invocation-unavailable", "gateway/definition-unavailable")) {
            val host = Host(mapOf(
                "/api/models/catalog" to { body -> missingMethod(rpcId(body), code) },
                "/api/session/modelCatalog" to { body -> ok(rpcId(body), SettingsFixtures.MODEL_CATALOG) },
            ))

            val result = DshApiClient(host).modelCatalog()

            assertEquals("$code must send the client to the older Remote", listOf("deepseek-flash", "deepseek-v4-pro"), (result as RpcResult.Ok).value.groups.single().models.map { it.id })
            assertEquals(listOf("/api/models/catalog", "/api/session/modelCatalog"), host.paths)
        }
    }

    @Test fun `a host with neither catalog remote reports the capability as unavailable`() = runTest {
        val host = Host(mapOf(
            "/api/models/catalog" to { notFound() },
            "/api/session/modelCatalog" to { notFound() },
        ))

        val error = (DshApiClient(host).modelCatalog() as RpcResult.Err).error

        assertEquals("capability-unavailable", error.code)
        assertEquals(listOf("/api/models/catalog", "/api/session/modelCatalog"), host.paths)
    }

    @Test fun `a refusal or a fault on the new path is returned as it came and the old one is not tried`() = runTest {
        val faults: List<Pair<String, (body: String) -> RpcHttpResponse>> = listOf(
            "unauthenticated" to { throw RpcTransportException(401, "HTTP 401: Unauthorized") },
            "forbidden" to { throw RpcTransportException(403, "HTTP 403: Forbidden") },
            "internal" to { throw RpcTransportException(500, "HTTP 500: Internal Server Error") },
            "internal" to { throw RpcTransportException(0, "connect failed") },
            // A 200 whose value is not a catalog: the call reached the host, and the answer is the problem.
            "internal" to { body -> ok(rpcId(body), """{"ok":true,"value":{"unexpected":true}}""") },
            // The host's own refusal of the call, in an envelope.
            "models/provider-credentials-unavailable" to { body ->
                ok(rpcId(body), """{"ok":false,"error":{"code":"models/provider-credentials-unavailable","message":"provider credentials are unavailable","details":{}}}""")
            },
        )
        for ((expected, answer) in faults) {
            val host = Host(mapOf(
                "/api/models/catalog" to answer,
                "/api/session/modelCatalog" to { body -> ok(rpcId(body), SettingsFixtures.MODEL_CATALOG) },
            ))

            val result = DshApiClient(host).modelCatalog()

            assertEquals("a $expected answer must be returned unchanged", expected, (result as RpcResult.Err).error.code)
            assertEquals("only the new path was asked", listOf("/api/models/catalog"), host.paths)
        }
    }

    @Test fun `initializeDefaultModel prefers models namespace on harness 0-2-3 and later`() = runTest {
        val host = Host(mapOf(
            "/api/models/initializeDefaultModel" to { body -> ok(rpcId(body), """{"ok":true,"value":null}""") },
            "/api/session/initializeDefaultModel" to { notFound() },
        ))
        assertEquals(RpcResult.Ok(Unit), DshApiClient(host).initializeDefaultModel())
        assertEquals(listOf("/api/models/initializeDefaultModel"), host.paths)
    }

    @Test fun `initializeDefaultModel falls back to session namespace on harness 0-2-2 and older`() = runTest {
        val host = Host(mapOf(
            "/api/models/initializeDefaultModel" to { notFound() },
            "/api/session/initializeDefaultModel" to { body -> ok(rpcId(body), """{"ok":true,"value":null}""") },
        ))
        assertEquals(RpcResult.Ok(Unit), DshApiClient(host).initializeDefaultModel())
        assertEquals(listOf("/api/models/initializeDefaultModel", "/api/session/initializeDefaultModel"), host.paths)
    }

    @Test fun `initializeDefaultModel returns refusals without trying the legacy path`() = runTest {
        val host = Host(mapOf(
            "/api/models/initializeDefaultModel" to { body ->
                ok(rpcId(body), """{"ok":false,"error":{"code":"models/provider-models-unavailable","message":"no models","details":{}}}""")
            },
            "/api/session/initializeDefaultModel" to { body -> ok(rpcId(body), """{"ok":true,"value":null}""") },
        ))
        val error = (DshApiClient(host).initializeDefaultModel() as RpcResult.Err).error
        assertEquals("models/provider-models-unavailable", error.code)
        assertEquals(listOf("/api/models/initializeDefaultModel"), host.paths)
    }
}
