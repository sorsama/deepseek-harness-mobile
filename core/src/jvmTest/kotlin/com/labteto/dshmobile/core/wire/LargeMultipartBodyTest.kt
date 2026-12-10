package com.labteto.dshmobile.core.wire

import java.util.Random
import kotlin.system.measureTimeMillis
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A `workspaceFiles/readBytes` answer carries the whole file as one multipart part, so the splitter
 * sees parts of many megabytes (the preview pulls files of up to 32 MiB).
 *
 * Splitting one has to cost time in proportion to its size. Handed a body that is already wholly in
 * memory, OkHttp's `MultipartReader` looks for the closing boundary from the start of what is left
 * on every 8 KiB it hands out, which is quadratic: seconds for a 15 MB file, on whichever thread
 * asked. These tests hold the JVM splitter to the answer and to the clock.
 */
class LargeMultipartBodyTest {

    private val boundary = "----dsh-test-boundary"
    private val contentType = "multipart/form-data; boundary=$boundary"

    private fun answer(data: ByteArray): ByteArray {
        val metadata = """{"type":"server-response","rpcId":"1","result":{"ok":true,"value":{"absolutePath":"/w/a.zip",""" +
            """"version":"v1","bytes":${data.size},"offset":0,"eof":true,"data":null}},""" +
            """"attachments":[{"path":["data"],"codec":"bytes","part":"bytes-0"}]}"""
        val head = "--$boundary\r\nContent-Disposition: form-data; name=\"metadata\"\r\n" +
            "Content-Type: application/json\r\n\r\n$metadata\r\n" +
            "--$boundary\r\nContent-Disposition: form-data; name=\"bytes-0\"\r\n" +
            "Content-Type: application/octet-stream\r\n\r\n"
        val tail = "\r\n--$boundary--\r\n"
        return head.toByteArray() + data + tail.toByteArray()
    }

    @Test
    fun `a part as large as the preview cap is split in linear time`() {
        val data = ByteArray(32 * 1024 * 1024).also { Random(7).nextBytes(it) }
        val body = answer(data)
        lateinit var parts: List<MultipartPart>
        val elapsed = measureTimeMillis { parts = readMultipartParts(contentType, body) }
        assertEquals(2, parts.size)
        assertEquals("form-data; name=\"bytes-0\"", parts[1].contentDisposition)
        assertArrayEquals(data, parts[1].body)
        // Linear is well under a second here; the quadratic scan took over a minute.
        assertTrue("splitting 32 MiB took $elapsed ms", elapsed < 10_000)
    }

    @Test
    fun `bytes that look like the start of a boundary stay in the part`() {
        // The closing delimiter short of its last character, then a byte that is not that
        // character, laid across the reader's 8 KiB steps at a different offset each time.
        val near = "\r\n--$boundary".dropLast(1).toByteArray() + 'x'.code.toByte()
        val data = ByteArray(96 * 1024) { (it % 251).toByte() }
        var at = 8 * 1024 - near.size
        while (at + near.size < data.size) {
            near.copyInto(data, at)
            at += 8 * 1024 + 3
        }
        val body = answer(data)
        val decoded = RpcMultipart.decode(contentType, body)
        assertArrayEquals(data, decoded.attachments[listOf("data")])
        assertArrayEquals(data, PortableMultipart.read(contentType, body)[1].body)
    }
}
