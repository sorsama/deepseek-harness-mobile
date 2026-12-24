package com.labteto.dshmobile.core.wire

import com.labteto.dshmobile.core.wire.dto.HostOpenPathValue
import kotlinx.coroutines.test.runTest
import kotlinx.io.Source
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Desktop file actions and reachability probing across harness 0.2.x and 0.3.x.
 *
 * Harness 0.2.3-alpha.3 (`desktop-files-remote`) moved `session/canOpenWorkspacePath` and
 * `session/openWorkspacePath` to `desktopFiles/canOpen` and `desktopFiles/open`. A 0.3 host
 * answers HTTP 404 for the old `session` paths, while a 0.2.2 host answers HTTP 404 for the
 * new `desktopFiles` paths. Only an absent-method answer (`capability-unavailable`) falls back;
 * every refusal, fault, or non-harness answer is returned unchanged.
 */
class DesktopFilesProbePathTest {

    private fun notFound(): Nothing = throw RpcTransportException(404, "HTTP 404: not found")

    private fun ok(rpcId: String, result: String) =
        RpcHttpResponse(200, """{"type":"server-response","rpcId":"$rpcId","result":$result}""", "application/json")

    private fun missingMethod(rpcId: String, code: String, endpoint: String) = ok(
        rpcId,
        """{"ok":false,"error":{"code":"$code","message":"no active Remote method exports this endpoint","details":{"endpoint":"$endpoint"}}}""",
    )

    private fun rpcId(body: String): String =
        WireJson.parseToJsonElement(body).jsonObject.getValue("rpcId").jsonPrimitive.content

    private class Host(private val answers: Map<String, (body: String) -> RpcHttpResponse>) : RpcTransport {
        val paths = ArrayList<String>()
        val bodies = ArrayList<String>()

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            paths += path
            bodies += body
            return answers.getValue(path)(body)
        }

        override suspend fun <T> download(path: String, consume: (String?, String?, Source) -> T): T = error("unused")
        override suspend fun upload(
            path: String,
            contentType: String,
            contentLength: Long,
            body: Source,
            onProgress: ((Long) -> Unit)?,
        ): RpcHttpResponse = error("unused")

        fun envelope(path: String): JsonObject = WireJson.parseToJsonElement(bodies[paths.indexOf(path)]).jsonObject
    }

    @Test fun `a 0-3 host serves canOpenWorkspacePath from desktopFiles canOpen`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { body -> ok(rpcId(body), """{"ok":true,"value":false}""") },
            "/api/session/canOpenWorkspacePath" to { notFound() },
        ))

        val result = DshApiClient(host).canOpenWorkspacePath()

        assertEquals(RpcResult.Ok(false), result)
        assertEquals(listOf("/api/desktopFiles/canOpen"), host.paths)
        assertEquals("desktopFiles/canOpen", host.envelope("/api/desktopFiles/canOpen").getValue("method").jsonPrimitive.content)
        assertEquals(JsonObject(emptyMap()), host.envelope("/api/desktopFiles/canOpen").getValue("payload").jsonObject.getValue("args"))
    }

    @Test fun `a 0-2-2 host falls back to session canOpenWorkspacePath on 404 or gateway missing method`() = runTest {
        val absentAnswers: List<(String) -> RpcHttpResponse> = listOf(
            { notFound() },
            { body -> missingMethod(rpcId(body), "gateway/invocation-unavailable", "desktopFiles/canOpen") },
            { body -> missingMethod(rpcId(body), "gateway/definition-unavailable", "desktopFiles/canOpen") },
        )
        for (absent in absentAnswers) {
            val host = Host(mapOf(
                "/api/desktopFiles/canOpen" to absent,
                "/api/session/canOpenWorkspacePath" to { body -> ok(rpcId(body), """{"ok":true,"value":true}""") },
            ))

            assertEquals(RpcResult.Ok(true), DshApiClient(host).canOpenWorkspacePath())
            assertEquals(listOf("/api/desktopFiles/canOpen", "/api/session/canOpenWorkspacePath"), host.paths)
        }
    }

    @Test fun `openWorkspacePath uses desktopFiles open on 0-3 and omits absent optional fields`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/open" to { body -> ok(rpcId(body), """{"ok":true,"value":{"opened":true}}""") },
            "/api/session/openWorkspacePath" to { notFound() },
        ))

        val result = DshApiClient(host).openWorkspacePath("sess-1", "/work/readme.md")

        assertEquals(RpcResult.Ok(HostOpenPathValue(opened = true)), result)
        assertEquals(listOf("/api/desktopFiles/open"), host.paths)
        val request = host.envelope("/api/desktopFiles/open")
            .getValue("payload").jsonObject
            .getValue("args").jsonObject
            .getValue("request").jsonObject
        assertEquals(buildJsonObject { put("path", "/work/readme.md") }, request)
        assertFalse("null optional fields must be omitted", "action" in request || "application" in request)
    }

    @Test fun `openWorkspacePath forwards optional reveal action and falls back to session openWorkspacePath on 0-2-2`() = runTest {
        val revealHost = Host(mapOf(
            "/api/desktopFiles/open" to { body -> ok(rpcId(body), """{"ok":true,"value":{"opened":true}}""") },
        ))
        assertEquals(
            RpcResult.Ok(HostOpenPathValue(opened = true)),
            DshApiClient(revealHost).openWorkspacePath("sess-1", "/work/readme.md", action = "reveal"),
        )
        val revealRequest = revealHost.envelope("/api/desktopFiles/open")
            .getValue("payload").jsonObject
            .getValue("args").jsonObject
            .getValue("request").jsonObject
        assertEquals(JsonPrimitive("reveal"), revealRequest["action"])

        val legacyHost = Host(mapOf(
            "/api/desktopFiles/open" to { notFound() },
            "/api/session/openWorkspacePath" to { body -> ok(rpcId(body), """{"ok":true,"value":{"opened":true}}""") },
        ))
        assertEquals(
            RpcResult.Ok(HostOpenPathValue(opened = true)),
            DshApiClient(legacyHost).openWorkspacePath("sess-1", "readme.md"),
        )
        assertEquals(listOf("/api/desktopFiles/open", "/api/session/openWorkspacePath"), legacyHost.paths)
        val legacyRequest = legacyHost.envelope("/api/session/openWorkspacePath")
            .getValue("payload").jsonObject
            .getValue("args").jsonObject
            .getValue("request").jsonObject
        assertEquals(
            buildJsonObject {
                put("sessionId", "sess-1")
                put("path", "readme.md")
            },
            legacyRequest,
        )
    }

    @Test fun `a non-harness server answering 404 to every probe path still classifies as not found`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { notFound() },
            "/api/session/canOpenWorkspacePath" to { notFound() },
            "/api/session/list" to { notFound() },
        ))

        val error = (DshApiClient(host).probeHarness() as RpcResult.Err).error

        assertEquals("capability-unavailable", error.code)
        assertEquals(TransportFailure.NOT_FOUND, TransportFailures.of(error))
        assertEquals(
            listOf("/api/desktopFiles/canOpen", "/api/session/canOpenWorkspacePath", "/api/session/list"),
            host.paths,
        )
    }

    @Test fun `non-absent probe faults stop immediately without masking the failure behind a fallback`() = runTest {
        val faults: List<Pair<String, (String) -> RpcHttpResponse>> = listOf(
            "unauthenticated" to { throw RpcTransportException(401, "HTTP 401: Unauthorized") },
            "forbidden" to { throw RpcTransportException(403, "HTTP 403: Forbidden") },
            "internal" to { throw RpcTransportException(500, "HTTP 500: Internal Server Error") },
            "internal" to { throw RpcTransportException(0, "connect failed") },
            "internal" to { RpcHttpResponse(200, "<html>not a harness</html>", "text/html") },
        )
        for ((expectedCode, answer) in faults) {
            val host = Host(mapOf(
                "/api/desktopFiles/canOpen" to answer,
                "/api/session/canOpenWorkspacePath" to { body -> ok(rpcId(body), """{"ok":true,"value":true}""") },
                "/api/session/list" to { body -> ok(rpcId(body), """{"ok":true,"value":{"items":[]}}""") },
            ))

            val error = (DshApiClient(host).probeHarness() as RpcResult.Err).error

            assertEquals(expectedCode, error.code)
            assertEquals(listOf("/api/desktopFiles/canOpen"), host.paths)
        }
    }

    @Test fun `a refusal on the legacy opener stops before session list`() = runTest {
        val host = Host(mapOf(
            "/api/desktopFiles/canOpen" to { notFound() },
            "/api/session/canOpenWorkspacePath" to { throw RpcTransportException(403, "HTTP 403: Forbidden") },
            "/api/session/list" to { body -> ok(rpcId(body), """{"ok":true,"value":{"items":[]}}""") },
        ))

        val error = (DshApiClient(host).probeHarness() as RpcResult.Err).error

        assertEquals("forbidden", error.code)
        assertEquals(listOf("/api/desktopFiles/canOpen", "/api/session/canOpenWorkspacePath"), host.paths)
    }
}
