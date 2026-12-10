package com.labteto.dshmobile.core.wire

import java.io.ByteArrayInputStream
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartReader
import okio.buffer
import okio.source

/**
 * JVM actual: OkHttp's own `MultipartReader`, which is what the unary client has always parsed with.
 *
 * The reader is given the body as a stream it pulls from, not as a `Buffer` that already holds all
 * of it. For every 8 KiB of a part it hands out, `MultipartReader` searches everything it has
 * buffered for the closing boundary. Over a stream that is the few KiB just pulled in; over a whole
 * body it is the rest of the file, every time, so a 15 MB `workspaceFiles/readBytes` answer cost
 * billions of byte comparisons (tens of seconds on a phone) where it now costs one pass.
 * `LargeMultipartBodyTest` holds this to the clock.
 */
internal actual fun readMultipartParts(contentType: String, body: ByteArray): List<MultipartPart> {
    val boundary = contentType.toMediaTypeOrNull()?.parameter("boundary")
        ?: throw IllegalArgumentException("multipart response carries no boundary")
    val parts = ArrayList<MultipartPart>()
    MultipartReader(ByteArrayInputStream(body).source().buffer(), boundary).use { reader ->
        while (true) {
            val part = reader.nextPart() ?: break
            parts += MultipartPart(part.headers["Content-Disposition"], part.body.readByteArray())
        }
    }
    return parts
}
