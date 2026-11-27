package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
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
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.di.CarEntryPoint
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

/**
 * Base para as listas de vídeos no carro: carrega, mostra miniaturas e abre o leitor ao tocar.
 * Cada ecrã só diz o título e de onde vêm os vídeos.
 */
abstract class CarVideoListScreen(carContext: CarContext) : Screen(carContext) {
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    protected val entryPoint: CarEntryPoint =
        EntryPointAccessors.fromApplication(carContext.applicationContext, CarEntryPoint::class.java)
    protected val coordinator: PlaybackCoordinator get() = entryPoint.playbackCoordinator()

    protected var videos: List<VideoItem> = emptyList()
        private set
    private var loading = true
    private var error: String? = null

    protected abstract val title: String

    protected abstract suspend fun load(): Result<List<VideoItem>>

    protected open val emptyMessage: String = "Nada para mostrar"

    /** Texto do botão "tudo" no canto; null para esconder. */
    protected open val playAllLabel: String? = "Reproduzir tudo"

    init {
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onCreate(owner: LifecycleOwner) = refresh()

                override fun onDestroy(owner: LifecycleOwner) = scope.cancel()
            },
        )
    }

    protected fun refresh() {
        scope.launch {
            loading = true
            invalidate()
            load()
                .onSuccess {
                    videos = it
                    error = null
                }.onFailure { error = it.message ?: "Erro ao carregar" }
            loading = false
            invalidate()
            CarImages.preload(carContext, videos) { invalidate() }
        }
    }

    /** Por omissão: a lista inteira passa a ser a fila, a começar no vídeo escolhido. */
    protected open fun onVideoSelected(index: Int) {
        scope.launch {
            coordinator.setQueueForCar(videos, index)
            coordinator.play()
            screenManager.push(CarPlayerScreen(carContext))
        }
    }

    private fun listLimit(): Int =
        runCatching {
            carContext
                .getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrDefault(6)

    override fun onGetTemplate(): Template {
        val builder =
            ListTemplate
                .Builder()
                .setTitle(title)
                .setHeaderAction(Action.BACK)

        if (loading) return builder.setLoading(true).build()

        val list = ItemList.Builder()
        when {
            error != null -> list.addItem(CarUi.messageRow(error!!))
            videos.isEmpty() -> list.addItem(CarUi.messageRow(emptyMessage))
            else -> {
                val current = coordinator.state.value.current?.videoId
                videos.take(listLimit()).forEachIndexed { index, video ->
                    list.addItem(
                        CarUi.videoRow(carContext, video, CarImages.cached(video), current = video.videoId == current) {
                            onVideoSelected(index)
                        },
                    )
                }
            }
        }
        builder.setSingleList(list.build())

        val label = playAllLabel
        if (label != null && videos.size > 1) {
            val playAll =
                Action
                    .Builder()
                    .setTitle(label)
                    .setOnClickListener {
                        scope.launch {
                            coordinator.setQueueForCar(videos)
                            coordinator.play()
                            screenManager.push(CarPlayerScreen(carContext))
                        }
                    }.build()
            builder.setActionStrip(ActionStrip.Builder().addAction(playAll).build())
        }
        return builder.build()
    }
}
