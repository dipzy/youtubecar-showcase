package pt.personal.youtubeparado.phone.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

@Singleton
class WidgetSync
@Inject
constructor(
    @ApplicationContext private val context: Context,
    coordinator: PlaybackCoordinator,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var refreshJob: Job? = null

    init {
        scope.launch {
            coordinator.state.collectLatest {
                refreshJob?.cancel()
                refreshJob =
                    scope.launch {
                        delay(400)
                        QueueWidgetProvider.refreshAll(context)
                    }
            }
        }
    }
}