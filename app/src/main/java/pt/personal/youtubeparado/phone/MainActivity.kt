package pt.personal.youtubeparado.phone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import pt.personal.youtubeparado.data.repository.VideoMetadataRepository
import pt.personal.youtubeparado.domain.UserNoticeBus
import pt.personal.youtubeparado.media.MediaLinks
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.phone.playback.PhonePlaybackEngine
import pt.personal.youtubeparado.phone.playback.PlaybackServiceController
import pt.personal.youtubeparado.phone.widget.WidgetSync
import pt.personal.youtubeparado.safety.PhoneDrivingMonitor
import pt.personal.youtubeparado.phone.ui.PhoneApp
import pt.personal.youtubeparado.phone.ui.theme.YouTubeParadoTheme
import pt.personal.youtubeparado.support.CrashReporter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var coordinator: PlaybackCoordinator

    @Inject lateinit var playbackEngine: PhonePlaybackEngine

    @Inject lateinit var playbackServiceController: PlaybackServiceController

    @Inject lateinit var phoneDrivingMonitor: PhoneDrivingMonitor

    @Inject lateinit var userNoticeBus: UserNoticeBus

    @Inject lateinit var videoMetadata: VideoMetadataRepository

    @Inject lateinit var widgetSync: WidgetSync

    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        playbackEngine.attachHost(this)
        ensureLocationForGpsFallback()
        ensureNotificationPermission()
        playbackEngine.startObserving()
        playbackServiceController.start()
        phoneDrivingMonitor.start()
        @Suppress("UNUSED_VARIABLE") val widget = widgetSync
        handleShareIntent(intent)

        setContent {
            YouTubeParadoTheme {
                Surface(Modifier.fillMaxSize()) {
                    PhoneApp()
                }
            }
        }
    }

    override fun onDestroy() {
        playbackEngine.detachHost(this)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val base = MediaLinks.parseStrict(text) ?: return
        lifecycleScope.launch {
            runCatching {
                val enriched = videoMetadata.enrich(base).getOrElse { base }
                coordinator.addToCarQueue(enriched)
                val n = coordinator.state.value.queue.size
                userNoticeBus.post(
                    "«${enriched.title.take(40)}» na fila ($n). Liga o Android Auto.",
                )
            }.onFailure {
                CrashReporter.record(it)
                userNoticeBus.post("Não foi possível guardar. Tenta colar a ligação no Início.")
            }
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun ensureLocationForGpsFallback() {
        val fine =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val coarse =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationPermission.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }
}