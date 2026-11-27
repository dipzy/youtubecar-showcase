package pt.personal.youtubeparado.player

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Size
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import pt.personal.youtubeparado.support.CrashReporter

/**
 * WebViewClient partilhado pelos leitores (carro e telemóvel).
 * Serve `https://parado.local/media?u=<content://…>` (vídeos do telemóvel, com suporte a Range
 * para poder avançar/recuar) e `…/thumb?u=…` (miniatura do vídeo local).
 */
class PlayerWebClient(context: Context) : WebViewClient() {
    private val appContext = context.applicationContext

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest,
    ): WebResourceResponse? {
        val url = request.url
        if (url.host != PlayerHtml.LOCAL_HOST) return null
        val target = url.getQueryParameter("u")?.let(Uri::parse)
        return runCatching {
            when {
                target == null -> null
                url.path == "/media" -> media(target, request.requestHeaders.rangeHeader())
                url.path == "/thumb" -> thumb(target)
                else -> null
            }
        }.onFailure(CrashReporter::record).getOrNull() ?: notFound()
    }

    private fun Map<String, String>?.rangeHeader(): String? =
        this?.entries?.firstOrNull { it.key.equals("Range", ignoreCase = true) }?.value

    private fun media(uri: Uri, range: String?): WebResourceResponse? {
        val resolver = appContext.contentResolver
        val mime = resolver.getType(uri) ?: "video/mp4"
        val size = sizeOf(uri)
        val baseHeaders = mutableMapOf("Accept-Ranges" to "bytes", "Access-Control-Allow-Origin" to "*")

        val parsed = HttpRange.parse(range, size)
        if (parsed == null || size <= 0) {
            val stream = resolver.openInputStream(uri) ?: return null
            if (size > 0) baseHeaders["Content-Length"] = size.toString()
            return WebResourceResponse(mime, null, 200, "OK", baseHeaders, stream)
        }
        val (start, end) = parsed
        val length = end - start + 1
        val stream = resolver.openInputStream(uri) ?: return null
        skipFully(stream, start)
        baseHeaders["Content-Range"] = "bytes $start-$end/$size"
        baseHeaders["Content-Length"] = length.toString()
        return WebResourceResponse(mime, null, 206, "Partial Content", baseHeaders, LimitedInputStream(stream, length))
    }

    private fun thumb(uri: Uri): WebResourceResponse? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val bitmap = appContext.contentResolver.loadThumbnail(uri, Size(640, 360), null)
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        return WebResourceResponse("image/jpeg", null, 200, "OK", emptyMap(), ByteArrayInputStream(bytes))
    }

    private fun sizeOf(uri: Uri): Long {
        runCatching {
            appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                if (fd.length > 0) return fd.length
            }
        }
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun notFound() = WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    companion object {
        private fun skipFully(stream: InputStream, count: Long) {
            var remaining = count
            while (remaining > 0) {
                val skipped = stream.skip(remaining)
                if (skipped > 0) {
                    remaining -= skipped
                } else if (stream.read() == -1) {
                    return
                } else {
                    remaining--
                }
            }
        }
    }

    private class LimitedInputStream(input: InputStream, private var remaining: Long) : FilterInputStream(input) {
        override fun read(): Int {
            if (remaining <= 0) return -1
            val b = super.read()
            if (b >= 0) remaining--
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val n = super.read(b, off, minOf(len.toLong(), remaining).toInt())
            if (n > 0) remaining -= n
            return n
        }

        override fun available(): Int = minOf(super.available().toLong(), remaining).toInt()
    }
}
