package com.labteto.dshmobile.ui.screens.main.preview

import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.wire.DshApiClient
import com.labteto.dshmobile.core.wire.OkHttpRpcTransport
import com.labteto.dshmobile.core.wire.RpcHttpResponse
import com.labteto.dshmobile.core.wire.RpcTransport
import com.labteto.dshmobile.core.wire.WireJson
import com.labteto.dshmobile.mockharness.MockHarness
import com.labteto.dshmobile.mockharness.PanelScenario
import com.labteto.dshmobile.ui.screens.main.PreviewTab
import java.io.ByteArrayOutputStream
import java.util.Random
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.Source
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * The loader against the mock harness, on one thread standing in for the main thread.
 *
 * What these hold is that a preview always ends up loaded, or with an error a Retry can get out of.
 * The cases are the ones a zip that is still being written produces: the file changes while it is
 * being read, the tab is told to start over mid-read, and Retry is pressed on a tab with no stat.
 */
class PreviewLoaderTest {

    /** Holds every call to [path] until [open] is completed; [reached] completes when one arrives. */
    private class Gate(val path: String) {
        val reached = CompletableDeferred<Unit>()
        val open = CompletableDeferred<Unit>()
    }

    private class GatedTransport(private val inner: RpcTransport) : RpcTransport {
        @Volatile var gate: Gate? = null

        override suspend fun post(path: String, body: String): RpcHttpResponse {
            gate?.takeIf { it.path == path }?.let {
                it.reached.complete(Unit)
                it.open.await()
            }
            return inner.post(path, body)
        }

        override suspend fun <T> download(
            path: String,
            consume: (contentType: String?, contentDisposition: String?, body: Source) -> T,
        ): T = inner.download(path, consume)

        override suspend fun upload(
            path: String,
            contentType: String,
            contentLength: Long,
            body: Source,
            onProgress: ((sent: Long) -> Unit)?,
        ): RpcHttpResponse = inner.upload(path, contentType, contentLength, body, onProgress)
    }

    private val harness = MockHarness()
    private val scenario = PanelScenario(harness)
    private val thread = Executors.newSingleThreadExecutor()
    private val main = thread.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + main)
    private lateinit var transport: GatedTransport
    private var online = true
    private val tab = PreviewTab("site.zip")
    private val first = bytes(1, 40_000)
    private val second = bytes(2, 50_000)

    private fun bytes(seed: Long, size: Int) = ByteArray(size).also { Random(seed).nextBytes(it) }

    /**
     * A loader over the mock host. The working directory is absent unless a test names one: with no
     * fallback, a link resolves against the workspace root alone, which is what most of these check.
     */
    private fun loader(
        tab: PreviewTab = this.tab,
        onDirectory: (String) -> Unit = {},
        workspaceRoot: () -> String? = { null },
        effectiveCwd: () -> String? = { null },
    ) = PreviewLoader(
        api = { if (online) DshApiClient(transport) else null },
        sessionId = "cold-child",
        tab = tab,
        scope = scope,
        string = { id -> if (id == R.string.panel_changed) CHANGED else "string $id" },
        resolver = { error("no content resolver in this test") },
        onDirectory = onDirectory,
        workspaceRoot = workspaceRoot,
        effectiveCwd = effectiveCwd,
    )

    @Before
    fun start() = runBlocking {
        scenario.files["site.zip"] = first
        transport = GatedTransport(OkHttpRpcTransport("http://127.0.0.1:${harness.start()}"))
    }

    @After
    fun stop() = runBlocking {
        scope.cancel()
        harness.stop()
        thread.shutdownNow()
        Unit
    }

    /** Runs [block] on the stand-in main thread, as a tap or a watch frame would. */
    private suspend fun onMain(block: () -> Unit) = withContext(main) { block() }

    private suspend fun settled(what: String, tab: PreviewTab = this.tab, done: () -> Boolean) {
        try {
            withTimeout(10_000) {
                while (!withContext(main) { !tab.busy && done() }) delay(10)
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            throw AssertionError("$what: busy=${tab.busy} error=${tab.error} stat=${tab.stat} bytes=${tab.bytes?.size}")
        }
    }

    @Test
    fun `a file is loaded with its stat`() = runBlocking {
        val loader = loader()
        onMain { loader.load() }
        settled("first load") { tab.bytes != null }
        assertArrayEquals(first, tab.bytes)
        assertEquals(first.size.toLong(), tab.stat?.bytes)
        assertNull(tab.error)
    }

    @Test
    fun `a link written from the working directory is found under it`() = runBlocking {
        // The model wrote the link relative to the directory it works in, and the workspace root has
        // no `art/` at all: the first stat misses, and the retry under the working directory is what
        // finds the file. The tab keeps the path as it was written.
        scenario.files["workdir/art/shot.png"] = first
        val nested = PreviewTab("art/shot.png")
        val loader = loader(
            tab = nested,
            workspaceRoot = { "/workspace" },
            effectiveCwd = { "/workspace/workdir" },
        )
        onMain { loader.load() }
        settled("load through the working directory", nested) { nested.bytes != null }
        assertArrayEquals(first, nested.bytes)
        assertEquals(first.size.toLong(), nested.stat?.bytes)
        assertNull(nested.error)
    }

    @Test
    fun `a directory link resolved under the working directory passes its resolved path to onDirectory`() = runBlocking {
        val dirTransport = object : RpcTransport {
            override suspend fun post(path: String, body: String): RpcHttpResponse {
                val env = WireJson.parseToJsonElement(body).jsonObject
                val rpcId = env.getValue("rpcId").jsonPrimitive.content
                val requested = env.getValue("payload").jsonObject.getValue("args").jsonObject
                    .getValue("path").jsonPrimitive.content
                val result = if (requested == "workdir/art") {
                    """{"ok":false,"error":{"code":"workspace-file/not-regular-file","message":"directory","details":{"kind":"directory"}}}"""
                } else {
                    """{"ok":false,"error":{"code":"workspace-file/not-found","message":"not found","details":{}}}"""
                }
                return RpcHttpResponse(200, """{"type":"server-response","rpcId":"$rpcId","result":$result}""", "application/json")
            }

            override suspend fun <T> download(
                path: String,
                consume: (String?, String?, Source) -> T,
            ): T = error("unused")

            override suspend fun upload(
                path: String,
                contentType: String,
                contentLength: Long,
                body: Source,
                onProgress: ((Long) -> Unit)?,
            ): RpcHttpResponse = error("unused")
        }
        var browsed: String? = null
        val nestedDir = PreviewTab("art")
        val loader = PreviewLoader(
            api = { DshApiClient(dirTransport) },
            sessionId = "cold-child",
            tab = nestedDir,
            scope = scope,
            string = { id -> "string $id" },
            resolver = { error("no content resolver in this test") },
            onDirectory = { browsed = it },
            workspaceRoot = { "/workspace" },
            effectiveCwd = { "/workspace/workdir" },
        )
        onMain { loader.load() }
        settled("directory handoff through the working directory", nestedDir) { browsed != null }
        assertEquals("workdir/art", browsed)
    }

    @Test
    fun `a read overtaken by a change is dropped and the file is read again`() = runBlocking {
        val loader = loader()
        val gate = Gate("/api/workspaceFiles/readBytes")
        transport.gate = gate
        onMain { loader.load() }
        gate.reached.await()
        // The file is written again while its bytes are on the way, and the host's change feed
        // clears the tab the way `WorkspacePanels` does.
        scenario.files["site.zip"] = second
        onMain { tab.stat = null; tab.bytes = null; tab.text = null }
        transport.gate = null
        gate.open.complete(Unit)
        settled("reload after the change") { tab.bytes != null }
        assertArrayEquals(second, tab.bytes)
        assertNotNull("the tab has a stat again, so it can be saved and opened full", tab.stat)
        assertEquals(second.size.toLong(), tab.stat?.bytes)
        assertNull(tab.error)
    }

    @Test
    fun `refresh during a read ends with the file loaded`() = runBlocking {
        val loader = loader()
        val gate = Gate("/api/workspaceFiles/readBytes")
        transport.gate = gate
        onMain { loader.load() }
        gate.reached.await()
        onMain { loader.refresh() }
        transport.gate = null
        gate.open.complete(Unit)
        settled("load after refresh") { tab.bytes != null }
        assertArrayEquals(first, tab.bytes)
        assertNotNull(tab.stat)
        assertNull(tab.error)
    }

    @Test
    fun `retry after a load that never got a stat reads the file`() = runBlocking {
        val loader = loader()
        online = false
        onMain { loader.load() }
        settled("offline load") { tab.error != null }
        assertNull(tab.stat)
        // Back online. Retry is `refresh`; the stat was null before it and still is, so nothing but
        // the loader itself can start the read.
        onMain { online = true; loader.refresh() }
        settled("retry") { tab.bytes != null || tab.error != null }
        assertNull(tab.error)
        assertArrayEquals(first, tab.bytes)
        assertNotNull(tab.stat)
    }

    @Test
    fun `a change between the stat and the read is an error that retry clears`() = runBlocking {
        val loader = loader()
        val gate = Gate("/api/workspaceFiles/readBytes")
        transport.gate = gate
        onMain { loader.load() }
        gate.reached.await()
        // Changed on disk with no word from the change feed: the read no longer matches the stat.
        scenario.files["site.zip"] = second
        transport.gate = null
        gate.open.complete(Unit)
        settled("mismatched read") { tab.error != null }
        assertEquals(CHANGED, tab.error)
        onMain { loader.refresh() }
        settled("retry") { tab.bytes != null || tab.error != null }
        assertNull(tab.error)
        assertArrayEquals(second, tab.bytes)
    }

    @Test
    fun `a copy is the file as it is now, not as it was when the preview opened`() = runBlocking {
        val loader = loader()
        onMain { loader.load() }
        settled("first load") { tab.bytes != null }
        // Rebuilt since, larger than one save window, and the tab still holds the old stat.
        val rebuilt = bytes(3, 700_000)
        scenario.files["site.zip"] = rebuilt
        val out = ByteArrayOutputStream()
        loader.streamTo(out)
        assertArrayEquals(rebuilt, out.toByteArray())
    }

    private companion object {
        const val CHANGED = "Content changed. Retry to reload."
    }
}
