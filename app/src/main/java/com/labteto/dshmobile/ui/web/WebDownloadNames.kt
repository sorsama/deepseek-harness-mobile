package com.labteto.dshmobile.ui.web

import android.webkit.URLUtil
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.util.Base64

/** A `data:` URL taken apart: what it holds and what the page says it is. */
internal class DataUrl(val mime: String, val bytes: ByteArray)

/**
 * The pure parts of saving a web page's download: which file name and type to offer in the "Save as"
 * dialog, and how a `data:` URL turns into bytes. Nothing here touches the network or the device.
 */
internal object WebDownloadNames {
    const val FALLBACK_MIME = "application/octet-stream"
    private const val FALLBACK_NAME = "download"
    private const val MAX_NAME = 120

    /** The media type alone: no parameters, lower case; a missing or malformed one becomes the generic binary type. */
    fun mime(mimeType: String?): String {
        val bare = mimeType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        val slash = bare.indexOf('/')
        val ok = slash > 0 && slash < bare.length - 1 && bare.none { it.isWhitespace() || it == ',' }
        return if (ok) bare else FALLBACK_MIME
    }

    /**
     * The name to suggest. [guess] is `URLUtil.guessFileName` in the app; whatever it returns is cut down
     * to a plain file name (no folders, no control characters, a sane length) so a hostile
     * `Content-Disposition` cannot steer the picker.
     */
    fun fileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
        guess: (String, String?, String?) -> String? = { u, c, m -> URLUtil.guessFileName(u, c, m) },
    ): String {
        val guessed = runCatching { guess(url, contentDisposition, mimeType) }.getOrNull().orEmpty()
        val last = guessed.substringAfterLast('/').substringAfterLast('\\')
        val clean = last.filter { it.code >= 0x20 && it.code != 0x7f && it !in "<>:\"|?*" }.trim().trim('.')
        if (clean.isEmpty()) return FALLBACK_NAME
        if (clean.length <= MAX_NAME) return clean
        // Keep the extension when cutting.
        val dot = clean.lastIndexOf('.')
        val ext = if (dot > 0 && clean.length - dot <= 12) clean.substring(dot) else ""
        return clean.substring(0, MAX_NAME - ext.length) + ext
    }

    /**
     * Where a redirect from [current] points: [location] resolved against it, or null when it is
     * missing, malformed or not `http(s)`. A move from https to http is refused, so a redirect cannot
     * downgrade the connection.
     */
    fun redirectTarget(current: String, location: String?): String? {
        if (location.isNullOrBlank()) return null
        val from = current.toHttpUrlOrNull() ?: return null
        val to = from.resolve(location.trim()) ?: return null
        if (from.isHttps && !to.isHttps) return null
        return to.toString()
    }

    /** Null when [url] is not a well-formed `data:` URL. */
    fun decodeDataUrl(url: String): DataUrl? {
        if (!url.startsWith("data:", ignoreCase = true)) return null
        val comma = url.indexOf(',')
        if (comma < 0) return null
        val header = url.substring(5, comma)
        val body = url.substring(comma + 1)
        val parts = header.split(';')
        val base64 = parts.any { it.trim().equals("base64", ignoreCase = true) }
        val type = parts.firstOrNull()?.takeIf { it.contains('/') }
        val bytes = try {
            if (base64) Base64.getMimeDecoder().decode(percentDecode(body)) else percentDecodeToBytes(body)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return DataUrl(mime(type ?: "text/plain"), bytes)
    }

    private fun percentDecode(s: String): String =
        if ('%' in s) String(percentDecodeToBytes(s), Charsets.ISO_8859_1) else s

    private fun percentDecodeToBytes(s: String): ByteArray {
        val out = ByteArrayOutputStream(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length && hex(s[i + 1]) >= 0 && hex(s[i + 2]) >= 0) {
                out.write(hex(s[i + 1]) * 16 + hex(s[i + 2]))
                i += 3
            } else if (Character.isHighSurrogate(c) && i + 1 < s.length) {
                // A character outside the BMP arrives as a surrogate pair: encode the pair together.
                out.write(s.substring(i, i + 2).toByteArray(Charsets.UTF_8))
                i += 2
            } else {
                out.write(c.toString().toByteArray(Charsets.UTF_8))
                i += 1
            }
        }
        return out.toByteArray()
    }

    private fun hex(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }
}
