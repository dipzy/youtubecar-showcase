package pt.personal.youtubeparado.phone.playback

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.support.CrashReporter
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.player.PlayerHtml
import pt.personal.youtubeparado.player.PlayerWebClient

/**
 * Leitor no telemóvel (YouTube IFrame, Twitch, HTML5/HLS ou ficheiro local) — só criado com Activity visível e quando está a tocar.
 */
@Singleton
class PhonePlaybackEngine
@Inject
constructor(
    @ApplicationContext private val appContext: Context,
    private val coordinator: PlaybackCoordinator,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var hostActivity = WeakReference<Activity>(null)
    private var webView: WebView? = null
    private var boundVideoId: String? = null
    private var lastVolume = 100

    fun attachHost(activity: Activity) {
        hostActivity = WeakReference(activity)
    }

    fun detachHost(activity: Activity) {
        if (hostActivity.get() === activity) {
            hostActivity = WeakReference(null)
            if (activity.isChangingConfigurations) return
            release()
        }
    }

    fun startObserving() {
        if (observing) return
        observing = true
        scope.launch {
            coordinator.state.collectLatest { state ->
                val item = state.current
                val id = item?.videoId
                // Com o vídeo visível no ecrã do carro, o telemóvel fica calado (evita som em duplicado).
                if (item == null || id.isNullOrBlank() || !state.isPlaying || state.carVideoActive) {
                    pause()
                    return@collectLatest
                }
                val host = hostActivity.get()
                if (host == null) {
                    return@collectLatest
                }
                ensureWebView(host)
                if (boundVideoId != id) {
                    boundVideoId = id
                    lastVolume = state.volumePercent
                    loadVideo(item, state.volumePercent)
                }
                if (state.volumePercent != lastVolume) {
                    lastVolume = state.volumePercent
                    setVolume(state.volumePercent)
                }
                play()
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebView(activity: Activity) {
        if (webView != null) return
        runCatching {
            webView =
                WebView(activity).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webChromeClient = WebChromeClient()
                    webViewClient = PlayerWebClient(activity)
                }
        }.onFailure {
            CrashReporter.record(it)
            webView = null
        }
    }

    private fun loadVideo(item: VideoItem, volume: Int) {
        val page = PlayerHtml.forItem(item, volume)
        webView?.loadDataWithBaseURL(page.baseUrl, page.html, "text/html", "UTF-8", null)
    }

    fun play() {
        webView?.evaluateJavascript("playVideo();", null)
    }

    fun pause() {
        webView?.evaluateJavascript("pauseVideo();", null)
    }

    fun setVolume(percent: Int) {
        webView?.evaluateJavascript("setVolume(${percent.coerceIn(0, 100)});", null)
    }

    fun volumeUp(step: Int = 10) {
        webView?.evaluateJavascript("volumeUp($step);", null)
    }

    fun volumeDown(step: Int = 10) {
        webView?.evaluateJavascript("volumeDown($step);", null)
    }

    fun release() {
        runCatching {
            webView?.destroy()
        }
        webView = null
        boundVideoId = null
    }

    private var observing = false
}