package pt.personal.youtubeparado.phone.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.phone.MainActivity

@AndroidEntryPoint
class PlaybackForegroundService : Service() {

    @Inject lateinit var coordinator: PlaybackCoordinator

    @Inject lateinit var mediaSession: PlaybackMediaSession

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        createChannel()
        scope.launch {
            coordinator.state.collectLatest { state ->
                val active = state.current != null && state.isPlaying
                if (active) {
                    showNotification(state.current?.title.orEmpty(), state.current?.channelTitle.orEmpty())
                } else if (state.current == null) {
                    stopSelf()
                } else {
                    showNotification(state.current?.title.orEmpty(), state.current?.channelTitle.orEmpty(), paused = true)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android exige startForeground() depressa após startForegroundService().
        showNotification(
            title = coordinator.state.value.current?.title.orEmpty(),
            artist = coordinator.state.value.current?.channelTitle.orEmpty(),
            paused = !coordinator.state.value.isPlaying,
        )
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun showNotification(
        title: String,
        artist: String,
        paused: Boolean = false,
    ) {
        val open =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setContentTitle(title.ifBlank { getString(R.string.app_name) })
                .setContentText(
                    buildString {
                        append(artist)
                        if (paused) append(" · Pausa")
                    },
                )
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(open)
                .setOngoing(!paused)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setStyle(
                    androidx.media.app.NotificationCompat
                        .MediaStyle()
                        .setMediaSession(mediaSession.sessionToken)
                        .setShowActionsInCompactView(0, 1),
                )
                .addAction(
                    NotificationCompat.Action(
                        android.R.drawable.ic_media_previous,
                        getString(R.string.notif_prev),
                        mediaSession.pendingAction(PlaybackMediaSession.Action.Previous),
                    ),
                )
                .addAction(
                    NotificationCompat.Action(
                        if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                        if (paused) getString(R.string.aa_play) else getString(R.string.aa_pause),
                        mediaSession.pendingAction(
                            if (paused) PlaybackMediaSession.Action.Play else PlaybackMediaSession.Action.Pause,
                        ),
                    ),
                )
                .addAction(
                    NotificationCompat.Action(
                        android.R.drawable.ic_media_next,
                        getString(R.string.notif_next),
                        mediaSession.pendingAction(PlaybackMediaSession.Action.Next),
                    ),
                )
                .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notif_channel_desc)
            }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "playback"
        private const val NOTIFICATION_ID = 42
    }
}