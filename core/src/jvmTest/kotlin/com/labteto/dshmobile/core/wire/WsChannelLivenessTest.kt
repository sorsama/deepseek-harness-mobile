package com.labteto.dshmobile.core.wire

import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * A half-open link: the upgrade succeeded, then the peer went silent without a reset, as a socket
 * does when the phone's network changes under it and no RST ever arrives. Nothing will ever be read
 * again, and TCP alone takes minutes to notice. The mux's own ping must end it within two intervals.
 */
class WsChannelLivenessTest {

    /** Accepts one WebSocket upgrade, then reads and discards everything: it never answers a ping. */
    private class SilentPeer : AutoCloseable {
        private val server = ServerSocket(0)
        private val accepted = mutableListOf<Socket>()
        val url = "http://127.0.0.1:${server.localPort}/api/remote.mux"

        init {
            thread(isDaemon = true) {
                runCatching {
                    val socket = server.accept()
                    synchronized(accepted) { accepted.add(socket) }
                    val input = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                    var key = ""
                    while (true) {
                        val line = input.readLine() ?: return@thread
                        if (line.isEmpty()) break
                        if (line.startsWith("Sec-WebSocket-Key:", ignoreCase = true)) key = line.substringAfter(':').trim()
                    }
                    val accept = Base64.getEncoder().encodeToString(
                        MessageDigest.getInstance("SHA-1").digest((key + WS_GUID).toByteArray(Charsets.ISO_8859_1)),
                    )
                    socket.getOutputStream().apply {
                        write(
                            ("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n" +
                                "Sec-WebSocket-Accept: $accept\r\n\r\n").toByteArray(Charsets.ISO_8859_1),
                        )
                        flush()
                    }
                    val sink = ByteArray(1024)
                    while (socket.getInputStream().read(sink) >= 0) Unit
                }
            }
        }

        override fun close() {
            synchronized(accepted) { accepted.forEach { runCatching { it.close() } } }
            server.close()
        }

        private companion object {
            const val WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        }
    }

    private class Probe : WsChannelSink {
        val opened = CountDownLatch(1)
        val closed = CountDownLatch(1)
        val cause = AtomicReference<Throwable?>()
        override fun onMessage(text: String) = Unit
        override fun onOpen() = opened.countDown()
        override fun onClosed(cause: Throwable?) {
            this.cause.set(cause)
            closed.countDown()
        }
    }

    private val peer = SilentPeer()
    private val base = OkHttpClient()

    @After
    fun tearDown() {
        peer.close()
        base.dispatcher.executorService.shutdown()
    }

    @Test
    fun `a peer that stops answering pings fails the socket within two intervals`() {
        val probe = Probe()
        val socket = WsChannel(peer.url, WsChannel.livenessClient(base, pingIntervalMs = 200), probe)
        socket.start()
        assertTrue("upgrade", probe.opened.await(5, TimeUnit.SECONDS))
        val openedAt = System.nanoTime()

        assertTrue("a silent link must be reported as failed", probe.closed.await(3, TimeUnit.SECONDS))
        val tookMs = (System.nanoTime() - openedAt) / 1_000_000
        assertNotNull("a dead link is a failure, not a clean close", probe.cause.get())
        assertTrue("took $tookMs ms", tookMs < 1_500)
        socket.close()
    }

    @Test
    fun `the mux client pings on its own interval and keeps the rest of the client`() {
        val shared = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
        val mux = WsChannel.livenessClient(shared)
        assertEquals(WsChannel.MUX_PING_INTERVAL_MS.toInt(), mux.pingIntervalMillis)
        assertEquals(shared.readTimeoutMillis, mux.readTimeoutMillis)
        assertTrue("shares the connection pool", shared.connectionPool === mux.connectionPool)
        shared.dispatcher.executorService.shutdown()
    }
}
