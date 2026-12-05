package com.labteto.dshmobile.ui.web

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The file name and type a download is offered under, and `data:` URLs turned into bytes. */
class WebDownloadNamesTest {
    private fun name(guessed: String?, url: String = "https://example.com/a") =
        WebDownloadNames.fileName(url, null, null) { _, _, _ -> guessed }

    @Test fun `mime drops parameters and case`() {
        assertEquals("application/zip", WebDownloadNames.mime("Application/ZIP; charset=binary"))
    }

    @Test fun `missing or malformed mime falls back to binary`() {
        assertEquals("application/octet-stream", WebDownloadNames.mime(null))
        assertEquals("application/octet-stream", WebDownloadNames.mime(""))
        assertEquals("application/octet-stream", WebDownloadNames.mime("zip"))
        assertEquals("application/octet-stream", WebDownloadNames.mime("text/"))
        assertEquals("application/octet-stream", WebDownloadNames.mime("a b/c"))
    }

    @Test fun `a plain name is kept`() {
        assertEquals("test.zip", name("test.zip"))
    }

    @Test fun `folders are cut off the name`() {
        assertEquals("passwd", name("../../etc/passwd"))
        assertEquals("evil.exe", name("C:\\Windows\\evil.exe"))
    }

    @Test fun `control and reserved characters are removed`() {
        assertEquals("ab.txt", name("a\u0000\n<b>.txt".replace("<", "").replace(">", "")))
        assertEquals("report.pdf", name("re:port?.pdf"))
    }

    @Test fun `an empty or throwing guess gives a generic name`() {
        assertEquals("download", name(""))
        assertEquals("download", name(null))
        assertEquals("download", name("..."))
        assertEquals("download", WebDownloadNames.fileName("u", null, null) { _, _, _ -> error("boom") })
    }

    @Test fun `a long name is cut but keeps its extension`() {
        val result = name("x".repeat(300) + ".tar.gz")
        assertTrue(result.length <= 120)
        assertTrue(result.endsWith(".gz"))
    }

    @Test fun `the guess gets the page's own values`() {
        var seen: List<String?> = emptyList()
        WebDownloadNames.fileName("https://h/x", "attachment; filename=\"t.zip\"", "application/zip") { u, c, m ->
            seen = listOf(u, c, m)
            "t.zip"
        }
        assertEquals(listOf<String?>("https://h/x", "attachment; filename=\"t.zip\"", "application/zip"), seen)
    }

    @Test fun `base64 data url decodes`() {
        val d = WebDownloadNames.decodeDataUrl("data:text/plain;base64,aGVsbG8gd29ybGQ=")
        assertNotNull(d)
        assertEquals("text/plain", d!!.mime)
        assertEquals("hello world", String(d.bytes))
    }

    @Test fun `base64 with charset and line breaks decodes`() {
        val d = WebDownloadNames.decodeDataUrl("data:text/csv;charset=utf-8;base64,YSxi\nLGM=")
        assertEquals("text/csv", d!!.mime)
        assertEquals("a,b,c", String(d.bytes))
    }

    @Test fun `percent encoded data url decodes and keeps plus signs`() {
        val d = WebDownloadNames.decodeDataUrl("data:text/plain,a%20b+c%0A%C3%A9")
        assertEquals("a b+c\n\u00e9", String(d!!.bytes, Charsets.UTF_8))
    }

    @Test fun `data url without a type is plain text`() {
        val d = WebDownloadNames.decodeDataUrl("data:,hi")
        assertEquals("text/plain", d!!.mime)
        assertArrayEquals("hi".toByteArray(), d.bytes)
    }

    @Test fun `redirects resolve against the current url`() {
        assertEquals("https://a.test/x/y", WebDownloadNames.redirectTarget("https://a.test/p/q", "/x/y"))
        assertEquals("https://a.test/p/z", WebDownloadNames.redirectTarget("https://a.test/p/q", "z"))
        assertEquals("https://b.test/f", WebDownloadNames.redirectTarget("https://a.test/p", "https://b.test/f"))
        assertEquals("http://b.test/f", WebDownloadNames.redirectTarget("http://a.test/p", "//b.test/f"))
    }

    @Test fun `redirects that are missing, odd or downgrading are refused`() {
        assertNull(WebDownloadNames.redirectTarget("https://a.test/", null))
        assertNull(WebDownloadNames.redirectTarget("https://a.test/", " "))
        assertNull(WebDownloadNames.redirectTarget("https://a.test/", "file:///etc/passwd"))
        assertNull(WebDownloadNames.redirectTarget("https://a.test/", "intent://x"))
        assertNull(WebDownloadNames.redirectTarget("https://a.test/", "http://a.test/f"))
    }

    @Test fun `bad data urls are refused`() {
        assertNull(WebDownloadNames.decodeDataUrl("https://example.com/"))
        assertNull(WebDownloadNames.decodeDataUrl("data:text/plain;base64"))
        assertNull(WebDownloadNames.decodeDataUrl("data:text/plain;base64,!!!not base64!!!"))
    }
}
