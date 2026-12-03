package com.labteto.dshmobile.core.wire

import com.labteto.dshmobile.core.wire.dto.RemoteEventFrame
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

/**
 * [ConnectionLoop.reconnectNow]: what the app calls when the phone's default network changes.
 *
 * A quick Wi-Fi to mobile switch used to cost a backoff sleep after the first failure and then a
 * second drop when the old network was torn down. The kick has to (1) drop a healthy generation that
 * is bound to the old network, (2) cut a pending backoff short, and (3) start the attempt count over
 * so the next failure is not punished for the ones before the switch.
 */
class ConnectionLoopReconnectNowTest {

    /** A socket that never touches the network; [behaviour] decides what its sink hears. */
    private class FakeChannel(
        private val sink: WsChannelSink,
        private val behaviour: FakeChannel.(WsChannelSink) -> Unit,
    ) : WsChannel("http://stub/api/remote.mux", OkHttpClient(), sink) {
        @Volatile
        var closed = false
        var onSend: (String) -> Unit = {}

        override fun start() = behaviour(sink)

        override fun send(text: String): Boolean {
            onSend(text)
            return true
        }

        override fun close() {
            closed = true
        }
    }

    private class Recorder : LoopSinks {
        val connected = CopyOnWriteArrayList<HostGeneration>()
        val failures = CopyOnWriteArrayList<Pair<Int, GenerationFailure>>()
        override fun onEventFrame(frame: RemoteEventFrame) = Unit
        override fun onConnected(generation: HostGeneration) {
            connected.add(generation)
        }
        override fun onStateChange(state: ConnectionState) = Unit
        override fun onGenerationFailed(attempt: Int, failure: GenerationFailure) {
            failures.add(attempt to failure)
        }
    }

    private fun streamIdOf(openMessage: String): String =
        Regex("\"streamId\":\"([^\"]+)\"").find(openMessage)!!.groupValues[1]

    /** A socket that opens and answers the `$events` open with a ready frame, then stays quiet. */
    private val healthy: FakeChannel.(WsChannelSink) -> Unit = { sink ->
        onSend = { text ->
            if (text.contains("\"type\":\"open\"")) {
                sink.onMessage(
                    """{"type":"item","streamId":"${streamIdOf(text)}",""" +
                        """"value":{"type":"ready","clientId":"client-1","host":{"home":"/home/demo"}}}""",
                )
            }
        }
        sink.onOpen()
    }

    /** A socket whose upgrade fails at once, as one does while the phone has no network. */
    private val refused: FakeChannel.(WsChannelSink) -> Unit = { sink ->
        sink.onClosed(java.io.IOException("Software caused connection abort"))
    }

    private suspend fun await(predicate: () -> Boolean): Boolean =
        withTimeoutOrNull(5_000) {
            while (!predicate()) kotlinx.coroutines.delay(5)
            true
        } ?: false

    @Test
    fun `a kick drops a connected generation and opens a new one without a backoff sleep`() = runBlocking {
        val recorder = Recorder()
        val sockets = CopyOnWriteArrayList<FakeChannel>()
        val sleeps = CopyOnWriteArrayList<Long>()
        val loop = ConnectionLoop(
            muxFactory = { RemoteStreamMux { sink -> FakeChannel(sink, healthy).also { sockets.add(it) } } },
            sinks = recorder,
            // A backoff that never ends: the second generation can only come from the kick skipping it.
            config = LoopConfig(streamOpenTimeoutMs = 1_000, readyTimeoutMs = 1_000, delay = { sleeps.add(it); awaitCancellation() }),
        )
        loop.start()
        assertTrue(await { recorder.connected.size == 1 })

        loop.reconnectNow()

        assertTrue("expected a second generation", await { recorder.connected.size == 2 })
        assertTrue("the old socket must be closed", sockets.first().closed)
        assertEquals("no backoff sleep between the two", emptyList<Long>(), sleeps.toList())
        loop.stop()
    }

    @Test
    fun `a kick cuts a backoff short and starts the attempt count over`() = runBlocking {
        val recorder = Recorder()
        val sleeps = CopyOnWriteArrayList<Long>()
        val loop = ConnectionLoop(
            muxFactory = { RemoteStreamMux { sink -> FakeChannel(sink, refused) } },
            sinks = recorder,
            config = LoopConfig(streamOpenTimeoutMs = 1_000, readyTimeoutMs = 1_000, delay = { sleeps.add(it); awaitCancellation() }),
        )
        loop.start()
        assertTrue(await { recorder.failures.size == 1 && sleeps.size == 1 })

        loop.reconnectNow()

        assertTrue("the kick must end the sleep", await { recorder.failures.size == 2 })
        loop.stop()
        assertEquals(listOf(1, 1), recorder.failures.map { it.first })
    }

    @Test
    fun `without a kick the loop keeps sleeping and counting`() = runBlocking {
        val recorder = Recorder()
        val loop = ConnectionLoop(
            muxFactory = { RemoteStreamMux { sink -> FakeChannel(sink, refused) } },
            sinks = recorder,
            config = LoopConfig(streamOpenTimeoutMs = 1_000, readyTimeoutMs = 1_000, delay = { }),
        )
        loop.start()
        assertTrue(await { recorder.failures.size >= 3 })
        loop.stop()
        assertEquals(listOf(1, 2, 3), recorder.failures.take(3).map { it.first })
    }

    @Test
    fun `a kick on a loop that is not running does nothing`() {
        val recorder = Recorder()
        val loop = ConnectionLoop(
            muxFactory = { RemoteStreamMux { sink -> FakeChannel(sink, healthy) } },
            sinks = recorder,
        )
        loop.reconnectNow()
        loop.start()
        loop.stop()
        loop.reconnectNow()
    }
}
