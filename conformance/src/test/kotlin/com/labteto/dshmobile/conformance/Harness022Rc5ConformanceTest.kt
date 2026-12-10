package com.labteto.dshmobile.conformance

import com.labteto.dshmobile.core.session.continuableFailureSeq
import com.labteto.dshmobile.core.team.AGENT_TEAM_PROJECTION
import com.labteto.dshmobile.core.team.parseAgentTeam
import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.core.wire.dto.AccountUiMetadata
import com.labteto.dshmobile.core.wire.dto.SessionCreateRequest
import com.labteto.dshmobile.core.wire.dto.SessionPromptRequest
import com.labteto.dshmobile.core.wire.dto.subagentEntriesFromCatalog
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * What harness 0.2.2-rc.2 through rc.5 changed under this client, asked of the real thing.
 *
 * Every test also holds on an older harness: each is written as "whichever of the two answers this
 * harness gives, the client reads it the way it should", because both are in the field.
 */
class Harness022Rc5ConformanceTest {

    private lateinit var harness: HarnessProcess
    private lateinit var client: HarnessClient

    @Before
    fun boot() {
        assumeTrue("no built harness checkout; see HarnessProcess", HarnessProcess.available())
        harness = HarnessProcess.start()
        client = HarnessClient(harness)
    }

    @After
    fun stop() {
        if (this::client.isInitialized) client.close()
        if (this::harness.isInitialized) harness.close()
    }

    private suspend fun newSession(): String {
        val created = client.api.sessionCreate(SessionCreateRequest(cwd = harness.workspacePath))
        return (created as? RpcResult.Ok)?.value?.sessionId ?: error("could not create a session: $created")
    }

    private suspend fun projections(sessionId: String): Map<String, JsonElement> {
        val listed = client.api.sessionList()
        val items = (listed as? RpcResult.Ok)?.value?.items ?: error("session/list failed: $listed")
        return items.single { it.sessionId == sessionId }.projections?.values.orEmpty()
    }

    /**
     * From rc.2 every session publishes `agentTeam`, with the mode off. Read as the older shape,
     * where the key's presence was the whole signal, that put a Team entry on every chat.
     */
    @Test
    fun `an ordinary new session has no team to show`() = runBlocking {
        val values = projections(newSession())
        assertNull(
            "a session nobody switched team mode on for must not read as a team: ${values[AGENT_TEAM_PROJECTION]}",
            parseAgentTeam(values[AGENT_TEAM_PROJECTION]),
        )
        // And nothing in its catalog, whichever way this harness publishes one.
        assertTrue(subagentEntriesFromCatalog(values["subagentCatalog"]) { false }.orEmpty().isEmpty())
    }

    /** A session with no failed turn offers nothing to continue, and the harness agrees when asked anyway. */
    @Test
    fun `a session with nothing to continue says so and refuses an empty prompt`() = runBlocking {
        val sessionId = newSession()
        val values = projections(sessionId)
        assertNull(continuableFailureSeq(values, running = false, isChild = false, queued = 0))

        val answer = client.api.sessionPrompt(
            SessionPromptRequest(requestId = "conformance-continue-1", sessionId = sessionId, mode = "queue", content = emptyList()),
        )
        // rc.2 and later: nothing to continue (`session/agent-busy`). Before: an empty prompt is
        // not a prompt (`gateway/bad-request`). Either way it is never taken as a message.
        val code = (answer as? RpcResult.Err)?.error?.code
        assertTrue("an empty prompt was not refused: $answer", code == "session/agent-busy" || code == "gateway/bad-request")
    }

    /**
     * The account's notices moved from `getUnnotifiedBonuses` to `getNotifications` in rc.2. The
     * client asks the new one first and the old one only when the harness has no such call, so
     * exactly one of them has to be there. Signed out, as this harness is, either answers null.
     */
    @Test
    fun `account notices are served by one of the two calls this client knows`() = runBlocking {
        val state = client.api.accountState()
        assumeTrue("this harness serves no account domain: $state", state is RpcResult.Ok)
        val meta = AccountUiMetadata(version = "conformance", locale = "en", timezoneOffsetSeconds = 0)

        val current = client.api.accountNotifications(meta)
        val older = client.api.accountBonuses(meta)
        fun missing(result: RpcResult<*>) = (result as? RpcResult.Err)?.error?.code == "capability-unavailable"
        assertTrue(
            "neither notices call is served: getNotifications=$current getUnnotifiedBonuses=$older",
            !missing(current) || !missing(older),
        )
        assertTrue("both notices calls are served, which no known harness does", missing(current) || missing(older))
        val served = if (missing(current)) older else current
        assertEquals("a signed-out account has no notices to offer", RpcResult.Ok(null), served)
    }
}
