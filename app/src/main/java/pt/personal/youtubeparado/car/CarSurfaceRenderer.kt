package pt.personal.youtubeparado.car

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.Surface
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import pt.personal.youtubeparado.player.PlayerPage
import pt.personal.youtubeparado.player.PlayerWebClient
import pt.personal.youtubeparado.support.CrashReporter

/**
 * Desenha uma WebView na [Surface] do Android Auto: VirtualDisplay privado + [Presentation].
 * (Sem a Presentation a WebView nunca é anexada a uma janela e o ecrã do carro fica preto.)
 *
 * A mesma WebView mostra o vídeo (carro parado) ou o cartão "A tocar" (em andamento).
 */
class CarSurfaceRenderer(context: Context) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var webView: WebView? = null
    private var loadedKey: String? = null

    val hasSurface: Boolean
        get() = webView != null

    fun attachSurface(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
    ) {
        main.post {
            releaseInternal()
            runCatching { create(surface, width, height, dpi) }.onFailure {
                CrashReporter.record(it)
                releaseInternal()
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun create(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
    ) {
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val vd =
            dm.createVirtualDisplay(
                "Parado",
                width.coerceAtLeast(1),
                height.coerceAtLeast(1),
                dpi.coerceAtLeast(120),
                surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
            )
        virtualDisplay = vd
        val display = vd.display ?: return
        val pres = Presentation(appContext, display)
        val view =
            WebView(pres.context).apply {
                setBackgroundColor(Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webChromeClient = WebChromeClient()
                webViewClient = PlayerWebClient(appContext)
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        pres.setContentView(view)
        pres.show()
        presentation = pres
        webView = view
        loadedKey = null
    }

    /** Carrega a página se ainda não for a que está visível (identificada por [key]). */
    fun show(
        key: String,
        page: PlayerPage,
    ) {
        main.post {
            val view = webView ?: return@post
            if (loadedKey == key) return@post
            loadedKey = key
            view.loadDataWithBaseURL(page.baseUrl, page.html, "text/html", "UTF-8", null)
        }
    }

    fun currentKey(): String? = loadedKey

    fun play() = js("playVideo();")

    fun pause() = js("pauseVideo();")

    fun setVolume(percent: Int) = js("setVolume(${percent.coerceIn(0, 100)});")

    /** Toque no ecrã do carro → toque na página (controlos do leitor, barra de progresso…). */
    fun click(
        x: Float,
        y: Float,
    ) {
        main.post {
            val view = webView ?: return@post
            val t = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0)
            val up = MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_UP, x, y, 0)
            view.dispatchTouchEvent(down)
            view.dispatchTouchEvent(up)
            down.recycle()
            up.recycle()
        }
    }

    fun release() {
        main.post { releaseInternal() }
    }

    private fun js(code: String) {
        main.post { webView?.evaluateJavascript(code, null) }
    }

    private fun releaseInternal() {
        runCatching { webView?.destroy() }
        webView = null
        runCatching { presentation?.dismiss() }
        presentation = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        loadedKey = null
    }
}
