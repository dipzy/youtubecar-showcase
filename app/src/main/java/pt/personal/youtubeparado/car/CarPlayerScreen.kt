package pt.personal.youtubeparado.car

import android.graphics.Rect
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.di.CarEntryPoint
import pt.personal.youtubeparado.domain.model.DrivingMode
import pt.personal.youtubeparado.domain.model.mayShowVideoOnCar
import pt.personal.youtubeparado.player.PlayerHtml
import pt.personal.youtubeparado.safety.ParkedStateGuard

/**
 * Leitor no ecrã do carro.
 * - Parado: vídeo da fonte atual desenhado na superfície (toques passam para o leitor).
 * - Em andamento / sem sinal: cartão "A tocar" (sem vídeo); o áudio continua no telemóvel.
 *
 * Barra: ⏮ ⏯ ⏭ e fila (máx. 4 botões no template de navegação); volume na barra do "mapa".
 */
class CarPlayerScreen(carContext: CarContext) : Screen(carContext) {
    private val appContext = carContext.applicationContext
    private val entryPoint = EntryPointAccessors.fromApplication(appContext, CarEntryPoint::class.java)
    private val coordinator = entryPoint.playbackCoordinator()
    private val phoneEngine = entryPoint.phonePlaybackEngine()

    private val renderer = CarSurfaceRenderer(appContext)
    private val parkedGuard = ParkedStateGuard(carContext, appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val appManager = carContext.getCarService(AppManager::class.java)

    private var surfaceReady = false
    private var lastVolume = -1

    private val parkedListener =
        object : ParkedStateGuard.Listener {
            override fun onParkedChanged(isParked: Boolean) {
                coordinator.setDrivingMode(if (isParked) DrivingMode.Parked else DrivingMode.Driving)
                // O render acontece quando o novo estado chega pelo StateFlow.
            }
        }

    private val surfaceCallback =
        object : SurfaceCallback {
            override fun onSurfaceAvailable(container: SurfaceContainer) {
                val surface = container.surface ?: return
                if (!surface.isValid) return
                renderer.attachSurface(surface, container.width, container.height, container.dpi)
                surfaceReady = true
                lastVolume = -1
                render()
            }

            override fun onSurfaceDestroyed(container: SurfaceContainer) {
                surfaceReady = false
                renderer.release()
                coordinator.setCarVideoActive(false)
            }

            override fun onVisibleAreaChanged(visibleArea: Rect) = Unit

            override fun onStableAreaChanged(stableArea: Rect) = Unit

            override fun onClick(
                x: Float,
                y: Float,
            ) {
                if (coordinator.state.value.drivingMode.mayShowVideoOnCar()) renderer.click(x, y)
            }
        }

    init {
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onCreate(owner: LifecycleOwner) {
                    appManager.setSurfaceCallback(surfaceCallback)
                    parkedGuard.addListener(parkedListener)
                    parkedGuard.start()
                    coordinator.setDrivingMode(if (parkedGuard.isParked()) DrivingMode.Parked else DrivingMode.Driving)
                    scope.launch {
                        coordinator.state.collect {
                            render()
                            invalidate()
                        }
                    }
                }

                override fun onDestroy(owner: LifecycleOwner) {
                    parkedGuard.removeListener(parkedListener)
                    parkedGuard.stop()
                    appManager.setSurfaceCallback(null)
                    renderer.release()
                    surfaceReady = false
                    coordinator.setCarVideoActive(false)
                    scope.cancel()
                }
            },
        )
    }

    /** Sincroniza a superfície com o estado: vídeo (parado) ou cartão "A tocar" (em andamento). */
    private fun render() {
        val st = coordinator.state.value
        val item = st.current
        if (!surfaceReady || item == null) {
            coordinator.setCarVideoActive(false)
            return
        }
        if (st.drivingMode.mayShowVideoOnCar()) {
            val key = "video:${item.videoId}"
            val fresh = renderer.currentKey() != key
            renderer.show(key, PlayerHtml.forItem(item, st.volumePercent, autoplay = st.isPlaying))
            if (!fresh) {
                if (st.isPlaying) renderer.play() else renderer.pause()
                if (st.volumePercent != lastVolume) renderer.setVolume(st.volumePercent)
            }
            lastVolume = st.volumePercent
            coordinator.setCarVideoActive(true)
        } else {
            val key = "card:${item.videoId}:${st.isPlaying}:${st.currentIndex}:${st.queue.size}"
            renderer.show(key, PlayerHtml.nowPlaying(item, st.isPlaying, st.currentIndex, st.queue.size))
            coordinator.setCarVideoActive(false)
        }
    }

    override fun onGetTemplate(): Template {
        val state = coordinator.state.value
        if (state.current == null) {
            return MessageTemplate
                .Builder(carContext.getString(R.string.aa_no_video))
                .setTitle("Nada a tocar")
                .setHeaderAction(Action.BACK)
                .build()
        }

        val controls =
            ActionStrip
                .Builder()
                .addAction(CarUi.iconAction(carContext, R.drawable.ic_car_prev) { scope.launch { coordinator.previous() } })
                .addAction(
                    CarUi.iconAction(
                        carContext,
                        if (state.isPlaying) R.drawable.ic_car_pause else R.drawable.ic_car_play,
                    ) { togglePlayPause() },
                ).addAction(CarUi.iconAction(carContext, R.drawable.ic_car_next) { scope.launch { coordinator.next() } })
                .addAction(CarUi.iconAction(carContext, R.drawable.ic_car_queue) { screenManager.push(CarQueueScreen(carContext)) })
                .build()

        val volume =
            ActionStrip
                .Builder()
                .addAction(CarUi.iconAction(carContext, R.drawable.ic_car_vol_down) { adjustVolume(-10) })
                .addAction(CarUi.iconAction(carContext, R.drawable.ic_car_vol_up) { adjustVolume(10) })
                .build()

        return NavigationTemplate
            .Builder()
            .setActionStrip(controls)
            .setMapActionStrip(volume)
            .build()
    }

    private fun togglePlayPause() {
        scope.launch {
            if (coordinator.state.value.isPlaying) {
                coordinator.pause()
                phoneEngine.pause()
            } else {
                coordinator.play()
            }
        }
    }

    private fun adjustVolume(delta: Int) {
        scope.launch {
            coordinator.stepVolume(delta)
            phoneEngine.setVolume(coordinator.state.value.volumePercent)
        }
    }
}
