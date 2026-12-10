package com.labteto.dshmobile.ui.web

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContract
import com.labteto.dshmobile.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.sink
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.io.OutputStream
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * The system "Save as" dialog for a download: the file name and type go in, the chosen document
 * comes out (null when the reader backed out).
 */
internal class SaveAsContract : ActivityResultContract<SaveAsContract.Offer, Uri?>() {
    class Offer(val fileName: String, val mime: String)

    override fun createIntent(context: Context, input: Offer): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.mime)
            .putExtra(Intent.EXTRA_TITLE, input.fileName)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}

/**
 * Saves what a web view would otherwise download to a place the reader picks.
 *
 * One instance per web view owner (the Browser tab, the add-on layer). A download asks "Save as"
 * first; then the bytes arrive by one of three routes:
 *  - `http(s)`: fetched here with the page's cookies and its User-Agent over a plain OkHttp client.
 *    That client carries none of the app's credentials, so a page cannot make the app send them.
 *  - `data:`: decoded in place.
 *  - `blob:`: only the page can read it, so a small script in the page copies it into a page variable
 *    as base64 and the app reads that back in pieces (`evaluateJavascript`; no bridge object is added
 *    to the page). The copy starts the moment the download starts, because pages revoke a blob URL
 *    right after they click it.
 *
 * A failed or cancelled transfer deletes the document the picker made, so no half file stays behind.
 */
internal class WebDownloads(
    private val activity: () -> ComponentActivity?,
    /** The cookie jar of the web view's profile (the Browser tab has its own). */
    private val cookies: () -> CookieManager,
    /** Whether the page may fetch this `http(s)` URL (a gate on top of what the web view already loaded). */
    private val allowed: (String) -> Boolean = { true },
    private val client: OkHttpClient = DEFAULT_CLIENT,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val keys = AtomicInteger()
    private var closed = false

    /** A download the web view refused to handle itself. */
    fun onDownload(view: WebView, url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        if (closed) return
        val host = activity()
        if (host == null) {
            report(view.context, false)
            return
        }
        val scheme = url.substringBefore(':', "").lowercase()
        val source: Source = when {
            scheme == "http" || scheme == "https" -> {
                if (!allowed(url)) return report(host, false)
                Source.Network(url, userAgent)
            }
            scheme == "data" -> Source.Bytes(WebDownloadNames.decodeDataUrl(url) ?: return report(host, false))
            scheme == "blob" -> Source.Blob(view, BlobCopy.start(view, url))
            else -> return report(host, false)
        }
        val mime = when (source) {
            is Source.Bytes -> source.data.mime
            else -> WebDownloadNames.mime(mimeType)
        }
        val name = WebDownloadNames.fileName(if (source is Source.Bytes) "" else url, contentDisposition, mime)
        val key = "dsh-web-download-${keys.incrementAndGet()}"
        lateinit var launcher: androidx.activity.result.ActivityResultLauncher<SaveAsContract.Offer>
        launcher = host.activityResultRegistry.register(key, SaveAsContract()) { uri ->
            launcher.unregister()
            if (uri == null) {
                if (source is Source.Blob) source.copy.discard()
            } else {
                transfer(host, source, uri)
            }
        }
        try {
            launcher.launch(SaveAsContract.Offer(name, mime))
        } catch (e: RuntimeException) {
            // No document provider on this phone (ActivityNotFoundException is a RuntimeException).
            launcher.unregister()
            if (source is Source.Blob) source.copy.discard()
            report(host, false)
        }
    }

    /** Stops transfers in flight (and removes their partial files); nothing starts after this. */
    fun close() {
        closed = true
        scope.cancel()
    }

    private fun transfer(host: ComponentActivity, source: Source, uri: Uri) {
        val resolver = host.contentResolver
        if (closed) {
            deleteQuietly(resolver, uri)
            return
        }
        scope.launch {
            val ok = try {
                withContext(Dispatchers.IO) { write(resolver, source, uri) }
            } catch (e: CancellationException) {
                withContext(NonCancellable) { deleteQuietly(resolver, uri) }
                throw e
            } catch (_: Exception) {
                false
            }
            if (!ok) withContext(NonCancellable) { deleteQuietly(resolver, uri) }
            report(host, ok)
        }
    }

    private suspend fun write(resolver: ContentResolver, source: Source, uri: Uri): Boolean {
        val out = resolver.openOutputStream(uri, "wt") ?: return false
        return out.use { stream ->
            when (source) {
                is Source.Bytes -> {
                    stream.write(source.data.bytes)
                    true
                }
                is Source.Network -> fetch(source, stream)
                is Source.Blob -> source.copy.pullInto(source.view, stream)
            }
        }
    }

    /**
     * Follows redirects by hand: every hop is checked against [allowed] again and gets only the cookies
     * stored for its own URL, so a redirect can neither leave the allowed site nor carry its cookies away.
     * Both are read on the main thread (the page's state and the cookie jar belong there).
     */
    private suspend fun fetch(source: Source.Network, out: OutputStream): Boolean {
        var url = source.url
        repeat(MAX_HOPS + 1) {
            val cookie: String = withContext<String>(Dispatchers.Main) {
                if (!allowed(url)) return@withContext REFUSED
                runCatching { cookies().getCookie(url) }.getOrNull().orEmpty()
            }
            if (cookie === REFUSED) return false
            val request = Request.Builder().url(url).apply {
                if (!source.userAgent.isNullOrBlank()) header("User-Agent", source.userAgent)
                if (cookie.isNotBlank()) header("Cookie", cookie)
            }.build()
            client.newCall(request).execute().use { response ->
                if (response.isRedirect) {
                    url = WebDownloadNames.redirectTarget(url, response.header("Location")) ?: return false
                    return@repeat
                }
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                val sink = out.sink().buffer()
                val src = body.source()
                val chunk = okio.Buffer()
                while (src.read(chunk, 64L * 1024) != -1L) {
                    currentCoroutineContext().ensureActive()
                    sink.write(chunk, chunk.size)
                }
                sink.flush()
                return true
            }
        }
        return false
    }

    private fun report(context: Context, ok: Boolean) {
        Toast.makeText(context, if (ok) R.string.preview_saved else R.string.preview_save_failed, Toast.LENGTH_SHORT).show()
    }

    private fun deleteQuietly(resolver: ContentResolver, uri: Uri) {
        val gone = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
        if (!gone) runCatching { resolver.delete(uri, null, null) }
    }

    private sealed interface Source {
        class Network(val url: String, val userAgent: String?) : Source
        class Bytes(val data: DataUrl) : Source
        class Blob(val view: WebView, val copy: BlobCopy) : Source
    }

    private companion object {
        const val MAX_HOPS = 5
        /** Marks a hop [allowed] refused (compared by identity). */
        val REFUSED = String()

        val DEFAULT_CLIENT: OkHttpClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}

/**
 * One page-side copy of a blob. [start] runs the copy in the page; [pullInto] waits for it and reads
 * it back as base64 in pieces small enough for `evaluateJavascript`.
 */
internal class BlobCopy private constructor(private val id: Int) {
    private val slot get() = "window.__dshDownloads[$id]"

    suspend fun pullInto(view: WebView, out: OutputStream): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS)
        while (true) {
            when (eval(view, "(window.__dshDownloads&&$slot)?$slot.state:'gone'")) {
                "done" -> break
                "pending" -> if (System.nanoTime() > deadline) return false else delay(150)
                else -> return false
            }
        }
        val length = eval(view, "$slot.data.length")?.toIntOrNull() ?: return false
        var at = 0
        while (at < length) {
            val piece = eval(view, "$slot.data.substring($at,${minOf(length, at + CHUNK)})") ?: return false
            out.write(Base64.getDecoder().decode(piece))
            at += CHUNK
        }
        discard(view)
        return true
    }

    fun discard() {
        // The view is not at hand when the reader backs out of the picker; the page variable is small
        // next to the page itself and goes with the document.
    }

    private fun discard(view: WebView) {
        view.post { view.evaluateJavascript("delete $slot", null) }
    }

    companion object {
        /**
         * Runs at the start of every document in a web view that wants blob downloads. Pages often revoke a
         * blob URL in the same breath as the click, before the app hears about the download; this keeps
         * the blob itself reachable for a minute after the revoke. It adds one page global and exposes
         * nothing of the app.
         */
        const val PAGE_SHIM = "(function(){var U=window.URL;if(!U||!U.createObjectURL||U.__dsh)return;" +
            "var c=U.createObjectURL.bind(U),r=U.revokeObjectURL.bind(U),m=window.__dshBlobs={};" +
            "U.createObjectURL=function(o){var u=c(o);if(o instanceof Blob)m[u]=o;return u};" +
            "U.revokeObjectURL=function(u){if(m[u])setTimeout(function(){delete m[u]},60000);return r(u)};" +
            "U.__dsh=1})()"

        private const val CHUNK = 786_432 // a multiple of 4: each piece decodes on its own
        private const val WAIT_SECONDS = 120L
        private val ids = AtomicInteger()

        fun start(view: WebView, url: String): BlobCopy {
            val copy = BlobCopy(ids.incrementAndGet())
            val script = "(function(u,id){var m=(window.__dshDownloads=window.__dshDownloads||{});" +
                "var s=m[id]={state:'pending',data:''};" +
                "(window.__dshBlobs&&window.__dshBlobs[u]?Promise.resolve(window.__dshBlobs[u]):fetch(u).then(function(r){return r.blob()}))" +
                ".then(function(b){var f=new FileReader();" +
                "f.onload=function(){var x=String(f.result);s.data=x.substring(x.indexOf(',')+1);s.state='done'};" +
                "f.onerror=function(){s.state='error'};f.readAsDataURL(b)})" +
                ".catch(function(){s.state='error'});return 1})(${JSONObject.quote(url)},${copy.id})"
            view.evaluateJavascript(script, null)
            return copy
        }

        /** A script's result as a string (numbers come back as their text); null when it failed or the view went away. */
        private suspend fun eval(view: WebView, script: String): String? =
            // A web view belongs to the main thread; the transfer itself runs on IO.
            withContext(Dispatchers.Main) {
                withTimeoutOrNull(10_000) { suspendCancellableCoroutine { cont ->
                    view.evaluateJavascript(script) { raw ->
                        val value = runCatching { JSONTokener(raw ?: "null").nextValue() }.getOrNull()
                        cont.resume(if (value == null || value == JSONObject.NULL) null else value.toString())
                    }
                } }
            }
    }
}
