package com.labteto.dshmobile.connection

import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.HarnessSession
import com.labteto.dshmobile.core.wire.RpcResult
import com.labteto.dshmobile.core.wire.SessionExchange
import com.labteto.dshmobile.core.wire.TransportFailures
import com.labteto.dshmobile.core.wire.dto.HostOpenPathValue
import com.labteto.dshmobile.mockharness.MockHarness
import com.labteto.dshmobile.mockharness.SessionMode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Direct-connection probing over a real socket across harness 0.2.2-rc.5 and 0.3.0-rc.4 shapes,
 * on both OkHttp (Android) and Ktor (iOS) transports.
 *
 * Regression coverage for #191: harness 0.3 moved `session/canOpenWorkspacePath` and
 * `session/openWorkspacePath` to `desktopFiles/canOpen` and `desktopFiles/open`, returning HTTP
 * 404 for the removed paths. Direct connection must recognise 0.3 hosts, 0.2.2 hosts, minimal
 * hosts without `workspace-files`, and still reject a non-harness server returning 404.
 */
@RunWith(Parameterized::class)
class ProbeHarnessCompatibilityTest(private val kind: TransportKind) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun kinds(): List<TransportKind> = TransportKind.parameters()
    }

    private fun probeOutcome(api: DshApiClient): ProbeOutcome = runBlocking {
        when (val result = api.probeHarness()) {
            is RpcResult.Ok -> ProbeOutcome.Reachable(description = null)
            is RpcResult.Err -> probeOutcomeOf(TransportFailures.of(result.error), relay = false, detail = result.error.message)
        }
    }

    @Test
    fun `harness 0-3 without session desktop opener probes reachable over direct connection`() = runBlocking {
        val harness = MockHarness(port = 0)
        // Strict 0.3.0-rc.4 shape: old session/* desktop openers return HTTP 404, and headless
        // Termux/Android hosts answer false to desktopFiles/canOpen.
        harness.onNotFound("session/canOpenWorkspacePath")
        harness.onNotFound("session/openWorkspacePath")
        harness.on("desktopFiles/canOpen") { JsonPrimitive(false) }
        val port = harness.start()
        try {
            val api = DshApiClient(kind.rpc("http://127.0.0.1:$port", 5_000, 5_000))
            assertTrue(probeOutcome(api) is ProbeOutcome.Reachable)
            assertEquals(RpcResult.Ok(false), api.canOpenWorkspacePath())
            assertEquals(RpcResult.Ok(HostOpenPathValue(opened = true)), api.openWorkspacePath("s1", "/tmp/a.txt"))
        } finally {
            harness.stop()
        }
    }

    @Test
    fun `harness 0-2-2 without desktopFiles namespace probes reachable via legacy opener`() = runBlocking {
        val harness = MockHarness(port = 0)
        // Strict 0.2.2-rc.5 shape: desktopFiles/* returns HTTP 404, session/* answers 200.
        harness.onNotFound("desktopFiles/canOpen")
        harness.onNotFound("desktopFiles/open")
        harness.on("session/openWorkspacePath") { buildJsonObject { put("opened", true) } }
        val port = harness.start()
        try {
            val api = DshApiClient(kind.rpc("http://127.0.0.1:$port", 5_000, 5_000))
            assertTrue(probeOutcome(api) is ProbeOutcome.Reachable)
            assertEquals(RpcResult.Ok(true), api.canOpenWorkspacePath())
            assertEquals(RpcResult.Ok(HostOpenPathValue(opened = true)), api.openWorkspacePath("s1", "a.txt"))
        } finally {
            harness.stop()
        }
    }

    @Test
    fun `minimal harness without any desktop opener falls back to session list`() = runBlocking {
        val harness = MockHarness(port = 0)
        harness.onNotFound("desktopFiles/canOpen")
        harness.onNotFound("session/canOpenWorkspacePath")
        harness.on("session/list") { buildJsonObject { putJsonArray("items") {} } }
        val port = harness.start()
        try {
            val api = DshApiClient(kind.rpc("http://127.0.0.1:$port", 5_000, 5_000))
            assertTrue(probeOutcome(api) is ProbeOutcome.Reachable)
        } finally {
            harness.stop()
        }
    }

    @Test
    fun `authenticated harness 0-3 reports unauthenticated before sign-in and reachable after`() = runBlocking {
        val harness = MockHarness(port = 0, session = SessionMode())
        harness.onNotFound("session/canOpenWorkspacePath")
        harness.on("desktopFiles/canOpen") { JsonPrimitive(false) }
        val port = harness.start()
        try {
            val baseUrl = "http://127.0.0.1:$port"
            val anonymous = DshApiClient(kind.rpc(baseUrl, 5_000, 5_000))
            assertEquals(ProbeOutcome.Unauthenticated, probeOutcome(anonymous))

            val granted = HarnessSession.exchange(baseUrl, "launch-token-test", kind.plain()) as SessionExchange.Granted
            val signedIn = DshApiClient(kind.rpc(baseUrl, 5_000, 5_000, cookie = granted.cookie))
            assertTrue(probeOutcome(signedIn) is ProbeOutcome.Reachable)
        } finally {
            harness.stop()
        }
    }

    @Test
    fun `a server answering 404 to every probe path is still classified as not a harness`() = runBlocking {
        val harness = MockHarness(port = 0)
        harness.onNotFound("desktopFiles/canOpen")
        harness.onNotFound("session/canOpenWorkspacePath")
        harness.onNotFound("session/list")
        val port = harness.start()
        try {
            val api = DshApiClient(kind.rpc("http://127.0.0.1:$port", 5_000, 5_000))
            assertEquals(ProbeOutcome.NotAHarness, probeOutcome(api))
        } finally {
            harness.stop()
        }
    }
}
