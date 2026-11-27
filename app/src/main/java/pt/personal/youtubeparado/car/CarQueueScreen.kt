package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.di.CarEntryPoint
import pt.personal.youtubeparado.domain.model.PlaybackUiState

class CarQueueScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val coordinator =
        EntryPointAccessors
            .fromApplication(carContext.applicationContext, CarEntryPoint::class.java)
            .playbackCoordinator()

    private var state = PlaybackUiState()

    init {
        scope.launch {
            coordinator.state.collectLatest { st ->
                state = st
                invalidate()
                CarImages.preload(carContext, st.queue) { invalidate() }
            }
        }
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) = scope.cancel()
            },
        )
    }

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        if (state.queue.isEmpty()) {
            list.addItem(CarUi.messageRow(carContext.getString(R.string.no_video_yet)))
        } else {
            val limit =
                runCatching {
                    carContext.getCarService(ConstraintManager::class.java).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
                }.getOrDefault(6)
            // Mostra a partir do vídeo atual, para o "a seguir" caber no ecrã.
            val start = state.currentIndex.coerceIn(0, (state.queue.size - limit).coerceAtLeast(0))
            state.queue.drop(start).take(limit).forEachIndexed { offset, video ->
                val index = start + offset
                list.addItem(
                    CarUi.videoRow(carContext, video, CarImages.cached(video), current = index == state.currentIndex) {
                        scope.launch {
                            coordinator.selectIndex(index)
                            coordinator.play()
                            screenManager.push(CarPlayerScreen(carContext))
                        }
                    },
                )
            }
        }
        return ListTemplate
            .Builder()
            .setTitle("Fila · ${state.queue.size}")
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }
}
