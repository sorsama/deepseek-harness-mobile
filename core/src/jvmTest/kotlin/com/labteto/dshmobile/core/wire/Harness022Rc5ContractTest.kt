package com.labteto.dshmobile.core.wire

import com.labteto.dshmobile.core.session.EventClassification
import com.labteto.dshmobile.core.session.EventFold
import com.labteto.dshmobile.core.session.RETRY_SOURCE_KIND
import com.labteto.dshmobile.core.session.SessionEventEnvelope
import com.labteto.dshmobile.core.session.UserMessageNode
import com.labteto.dshmobile.core.wire.dto.AccountNotificationBatch
import com.labteto.dshmobile.core.wire.dto.SubagentListEntry
import com.labteto.dshmobile.core.wire.dto.resolveSubagentReference
import com.labteto.dshmobile.core.wire.dto.subagentEntriesFromCatalog
import com.labteto.dshmobile.core.wire.dto.subagentEntryId
import com.labteto.dshmobile.core.wire.dto.subagentEntryName
import kotlinx.coroutines.test.runTest
import kotlinx.io.Source
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What changed for this client between harness 0.2.2-rc.1 and 0.2.2-rc.5 (`dsh-v0.2.2-rc.5`,
 * 9c2670d3bce5275e0d1610272958121af87787bb), and that an rc.1 host still reads as it did.
 *
 * The payloads are transcribed from the harness's own types and tests at that tag, each test
 * naming where, not captured from a running host. The real-host side of the same contract is the
 * `:conformance` suite.
 */
class Harness022Rc5ContractTest {

    /** Answers each endpoint from [answers], 404 for one it has none for, and remembers what it was sent. */
    private class ScriptedTransport(private val answers: Map<String, String>) : RpcTransport {
        val calls = mutableListOf<Pair<String, JsonObject>>()

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            val request = WireJson.parseToJsonElement(body).jsonObject
            val endpoint = path.removePrefix("/api/")
            calls += endpoint to request.getValue("payload").jsonObject.getValue("args").jsonObject
            val result = answers[endpoint] ?: throw RpcTransportException(404, "HTTP 404")
            return RpcHttpResponse(200, """{"type":"server-response","rpcId":${request.getValue("rpcId")},"result":$result}""")
        }

        override suspend fun <T> download(path: String, consume: (String?, String?, Source) -> T): T = error("unused")
        override suspend fun upload(
            path: String, contentType: String, contentLength: Long, body: Source, onProgress: ((Long) -> Unit)?,
        ): RpcHttpResponse = error("unused")
    }

    private val accepted = """{"ok":true,"value":{"accepted":true}}"""

    // ---- subagents/interruptByUser -----------------------------------------------------------

    @Test fun `a child is interrupted by its id alone where the harness has the user call`() = runTest {
        // subagent/src/index.ts at rc.5: `interruptByUser(childSessionId)`. The gateway refuses an
        // argument the method does not declare, so the parent must not ride along.
        val transport = ScriptedTransport(mapOf("subagents/interruptByUser" to accepted))
        val result = DshApiClient(transport).subagentInterrupt("child-1", "parent-1")
        assertTrue((result as RpcResult.Ok).value.accepted)
        assertEquals(
            listOf("subagents/interruptByUser" to buildJsonObject { put("childSessionId", "child-1") }),
            transport.calls,
        )
    }

    @Test fun `an older harness without the user call is asked the way it understands`() = runTest {
        // Through 0.2.2-rc.1 the call was `interruptByParent(childSessionId, parentSessionId, mode)`.
        val transport = ScriptedTransport(mapOf("subagents/interruptByParent" to accepted))
        val result = DshApiClient(transport).subagentInterrupt("child-1", "parent-1")
        assertTrue((result as RpcResult.Ok).value.accepted)
        assertEquals(listOf("subagents/interruptByUser", "subagents/interruptByParent"), transport.calls.map { it.first })
        assertEquals(
            buildJsonObject {
                put("childSessionId", "child-1")
                put("parentSessionId", "parent-1")
                put("mode", "continuable")
            },
            transport.calls.last().second,
        )
    }

    @Test fun `a refusal from the user call is the answer, not a reason to try the old one`() = runTest {
        val refused = """{"ok":false,"error":{"code":"subagent/not-found","message":"no such child","details":null}}"""
        val transport = ScriptedTransport(mapOf("subagents/interruptByUser" to refused, "subagents/interruptByParent" to accepted))
        val result = DshApiClient(transport).subagentInterrupt("child-1", "parent-1")
        assertEquals("subagent/not-found", (result as RpcResult.Err).error.code)
        assertEquals(1, transport.calls.size)
    }

    // ---- subagentCatalog names ---------------------------------------------------------------

    /** catalog.spec.ts at rc.5: continuable and external rows carry the child's `name`; one-shot rows do not. */
    private val namedCatalog = WireJson.parseToJsonElement(
        """[
          {"id":"sess-reviewer","createdAt":2,"mode":"continuable","label":"Review","name":"reviewer"},
          {"id":"sess-external","createdAt":3,"mode":"external","label":"External work","name":"agent-1"},
          {"id":"sess-once","createdAt":4,"mode":"one-shot","label":"Count the files"},
          {"id":"sess-old","createdAt":1,"mode":"continuable","label":"Before names"}
        ]""",
    )

    @Test fun `catalog rows keep the name the harness gave the child`() {
        val entries = subagentEntriesFromCatalog(namedCatalog) { it == "sess-reviewer" }!!
        assertEquals(listOf("reviewer", "agent-1", null, null), entries.map(::subagentEntryName))
        assertEquals(listOf("sess-reviewer", "sess-external", "sess-once", "sess-old"), entries.map(::subagentEntryId))
        val reviewer = entries[0] as SubagentListEntry.ChildContinuable
        assertEquals("Review", reviewer.label)
        assertEquals("running", reviewer.activity)
    }

    @Test fun `a receipt's name, path or id finds the child it started`() {
        val entries = subagentEntriesFromCatalog(namedCatalog) { false }!!
        // tool-subagent at rc.5 answers `started subagent <name>`; through rc.1 it was the session id.
        assertEquals("sess-reviewer", resolveSubagentReference(entries, "reviewer")?.let(::subagentEntryId))
        assertEquals("sess-external", resolveSubagentReference(entries, "agent-1")?.let(::subagentEntryId))
        // A child started deeper in the tree is named by its path; its parent's catalog knows the last segment.
        assertEquals("sess-reviewer", resolveSubagentReference(entries, "lead-helper/reviewer")?.let(::subagentEntryId))
        assertEquals("sess-once", resolveSubagentReference(entries, "sess-once")?.let(::subagentEntryId))
        assertNull(resolveSubagentReference(entries, "nobody"))
        assertNull(resolveSubagentReference(entries, ""))
    }

    @Test fun `an id wins over a child that happens to be named like it`() {
        val entries = listOf<SubagentListEntry>(
            SubagentListEntry.ChildContinuable(id = "a", activity = "inactive", hasChildren = false, label = "A", name = "b"),
            SubagentListEntry.ChildContinuable(id = "b", activity = "inactive", hasChildren = false, label = "B", name = "c"),
        )
        assertEquals("B", (resolveSubagentReference(entries, "b") as SubagentListEntry.ChildContinuable).label)
    }

    // ---- team/mode ---------------------------------------------------------------------------

    @Test fun `switching team mode is recorded without a transcript row`() {
        // agent-team/src/projection.ts at rc.5: `team/mode` carries `{enabled}` and nothing else.
        assertTrue("team/mode" in EventClassification.LOG_ONLY)
        val snapshot = EventFold("s").fold(
            listOf(SessionEventEnvelope("team/mode", 3, 0, JsonObject(mapOf("enabled" to JsonPrimitive(true))))),
        )
        assertTrue(snapshot.nodes.isEmpty())
    }

    // ---- continuing a failed turn ------------------------------------------------------------

    @Test fun `a request to continue is an empty user message that says where it came from`() {
        // session-controller/tests/continuation.host.spec.ts at rc.5: `content: []`, `source.kind: "retry"`.
        val data = WireJson.parseToJsonElement(
            """{"id":"m-retry","role":"user","content":[],"source":{"kind":"retry","rpcId":"continue-1"}}""",
        )
        val node = EventFold("s").fold(listOf(SessionEventEnvelope("user/message", 9, 0, data))).nodes.single() as UserMessageNode
        assertEquals(RETRY_SOURCE_KIND, node.sourceKind)
        assertTrue(node.blocks.isEmpty())
        // Not the reader's words, so it is never drawn as their bubble.
        assertTrue(node.isInjectedContext)
    }

    // ---- account/getNotifications ------------------------------------------------------------

    @Test fun `an account notice decodes with its actions and without the fields it may omit`() {
        // api/account-controller/src/types.ts at rc.5: AccountNotificationBatch.
        val batch = WireJson.decodeFromString(
            AccountNotificationBatch.serializer(),
            """{"nextPollAfterSeconds":300,"notifications":[
              {"id":"n-1","createdAt":"2026-12-01T00:00:00.000Z","displayUntil":null,"title":"Bonus","body":"You got credit.",
               "actions":[{"label":"View","style":"primary","target":{"type":"app_route","name":"account"}},
                          {"label":"Later","style":"secondary","target":{"type":"dismiss"}}],
               "data":{"anything":1}}
            ]}""",
        )
        val notice = batch.notifications.single()
        assertEquals("n-1", notice.id)
        assertNull(notice.displayUntil)
        assertEquals(listOf("app_route", "dismiss"), notice.actions.map { it.target.type })
        assertEquals("account", notice.actions[0].target.name)
    }
}
