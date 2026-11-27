package pt.personal.youtubeparado.phone.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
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
class PlaybackMediaSession
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val coordinator: PlaybackCoordinator,
    private val engine: PhonePlaybackEngine,
) {
    enum class Action {
        Play,
        Pause,
        Next,
        Previous,
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var started = false

    private val session: MediaSessionCompat =
        MediaSessionCompat(context, "YouTubeParado").apply {
            setCallback(
                object : MediaSessionCompat.Callback() {
                    override fun onPlay() {
                        scope.launch { coordinator.play(); engine.play() }
                    }

                    override fun onPause() {
                        scope.launch { coordinator.pause(); engine.pause() }
                    }

                    override fun onSkipToNext() {
                        scope.launch { coordinator.next() }
                    }

                    override fun onSkipToPrevious() {
                        scope.launch { coordinator.previous() }
                    }
                },
            )
            isActive = true
        }

    val sessionToken get() = session.sessionToken

    fun start() {
        if (started) return
        started = true
        scope.launch {
            coordinator.state.collectLatest { state ->
                val video = state.current
                session.setMetadata(
                    MediaMetadataCompat
                        .Builder()
                        .apply {
                            if (video != null) {
                                putString(MediaMetadataCompat.METADATA_KEY_TITLE, video.title)
                                putString(MediaMetadataCompat.METADATA_KEY_ARTIST, video.channelTitle)
                            }
                        }.build(),
                )
                val actions =
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
                val playbackState =
                    when {
                        state.isPlaying -> PlaybackStateCompat.STATE_PLAYING
                        video != null -> PlaybackStateCompat.STATE_PAUSED
                        else -> PlaybackStateCompat.STATE_NONE
                    }
                session.setPlaybackState(
                    PlaybackStateCompat
                        .Builder()
                        .setActions(actions)
                        .setState(playbackState, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1f)
                        .build(),
                )
            }
        }
    }

    fun pendingAction(action: Action): PendingIntent {
        val intent =
            Intent(context, PlaybackActionReceiver::class.java).apply {
                this.action = action.name
            }
        val requestCode = action.ordinal
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}