package pt.personal.youtubeparado.phone.playback

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

@Singleton
class PlaybackServiceController
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val coordinator: PlaybackCoordinator,
    private val mediaSession: PlaybackMediaSession,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observing = false

    fun start() {
        if (observing) return
        observing = true
        mediaSession.start()
        scope.launch {
            coordinator.state.collectLatest { state ->
                val needsFg = state.current != null && state.isPlaying
                if (needsFg) {
                    val intent = Intent(context, PlaybackForegroundService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ContextCompat.startForegroundService(context, intent)
                    } else {
                        context.startService(intent)
                    }
                }
            }
        }
    }
}