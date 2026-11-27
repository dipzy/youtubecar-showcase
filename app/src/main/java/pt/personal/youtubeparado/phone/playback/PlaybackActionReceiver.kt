package pt.personal.youtubeparado.phone.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.di.PlaybackEntryPoint

class PlaybackActionReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onReceive(context: Context, intent: Intent?) {
        val action =
            runCatching { PlaybackMediaSession.Action.valueOf(intent?.action ?: return) }.getOrNull()
                ?: return
        val entry = EntryPointAccessors.fromApplication(context, PlaybackEntryPoint::class.java)
        val coordinator = entry.playbackCoordinator()
        val engine = entry.phonePlaybackEngine()
        val pending = goAsync()
        scope.launch {
            when (action) {
                PlaybackMediaSession.Action.Play -> {
                    coordinator.play()
                    engine.play()
                }
                PlaybackMediaSession.Action.Pause -> {
                    coordinator.pause()
                    engine.pause()
                }
                PlaybackMediaSession.Action.Next -> coordinator.next()
                PlaybackMediaSession.Action.Previous -> coordinator.previous()
            }
            pending.finish()
        }
    }
}