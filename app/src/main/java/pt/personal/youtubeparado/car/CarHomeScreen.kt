package pt.personal.youtubeparado.car

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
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

/** Ecrã inicial no carro: o que está a tocar + uma entrada por fonte. */
class CarHomeScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val entryPoint =
        EntryPointAccessors.fromApplication(carContext.applicationContext, CarEntryPoint::class.java)
    private val coordinator = entryPoint.playbackCoordinator()

    private var state: PlaybackUiState = PlaybackUiState()
    private var currentArt: Bitmap? = null

    init {
        coordinator.setCarSessionActive(true)
        scope.launch {
            coordinator.state.collectLatest { st ->
                val changedItem = st.current?.videoId != state.current?.videoId
                state = st
                if (changedItem) currentArt = st.current?.let { CarImages.cached(it) }
                invalidate()
                val current = st.current
                if (current != null && currentArt == null) {
                    currentArt = CarImages.load(carContext, current)
                    if (currentArt != null) invalidate()
                }
            }
        }
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    coordinator.setCarSessionActive(false)
                    scope.cancel()
                }
            },
        )
    }

    override fun onGetTemplate(): Template {
        val items = ItemList.Builder()
        val current = state.current

        if (current != null) {
            val image = currentArt?.let(CarUi::bitmapIcon) ?: CarUi.icon(carContext, R.drawable.ic_tile_continue)
            items.addItem(
                GridItem
                    .Builder()
                    .setTitle(current.title)
                    .setText(if (state.isPlaying) "A tocar · ${current.source.label}" else "Continuar · ${current.source.label}")
                    .setImage(image, if (currentArt != null) GridItem.IMAGE_TYPE_LARGE else GridItem.IMAGE_TYPE_ICON)
                    .setOnClickListener { openPlayer() }
                    .build(),
            )
        }

        items.addItem(
            tile(
                title = carContext.getString(R.string.aa_queue_title),
                text = carContext.getString(R.string.aa_queue_count, state.queue.size),
                icon = R.drawable.ic_tile_queue,
            ) { screenManager.push(CarQueueScreen(carContext)) },
        )
        items.addItem(
            tile("YouTube", "Pesquisa, subscrições…", R.drawable.ic_tile_subs) {
                screenManager.push(CarYouTubeScreen(carContext))
            },
        )
        items.addItem(
            tile("Canais e streams", "Twitch, IPTV, links", R.drawable.ic_tile_live) {
                screenManager.push(CarSavedMediaScreen(carContext, CarSavedMediaScreen.Kind.LIVE))
            },
        )
        items.addItem(
            tile("No telemóvel", "Vídeos guardados", R.drawable.ic_tile_phone) {
                screenManager.push(CarSavedMediaScreen(carContext, CarSavedMediaScreen.Kind.PHONE))
            },
        )

        return GridTemplate
            .Builder()
            .setTitle(carContext.getString(R.string.car_app_name))
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(items.build())
            .build()
    }

    private fun openPlayer() {
        scope.launch {
            coordinator.play()
            screenManager.push(CarPlayerScreen(carContext))
        }
    }

    private fun tile(
        title: String,
        text: String,
        @DrawableRes icon: Int,
        onClick: () -> Unit,
    ): GridItem =
        GridItem
            .Builder()
            .setTitle(title)
            .setText(text)
            .setImage(CarUi.icon(carContext, icon), GridItem.IMAGE_TYPE_LARGE)
            .setOnClickListener { onClick() }
            .build()
}

/** Sub-menu YouTube (precisa da chave da API para pesquisa/subscrições). */
class CarYouTubeScreen(carContext: CarContext) : Screen(carContext) {
    private val apiConfigured = pt.personal.youtubeparado.BuildConfig.YOUTUBE_API_KEY.isNotBlank()

    override fun onGetTemplate(): Template {
        val items = ItemList.Builder()
        if (apiConfigured) {
            items.addItem(item(carContext.getString(R.string.aa_search), R.drawable.ic_tile_search) { CarSearchScreen(carContext) })
            items.addItem(item(carContext.getString(R.string.aa_subscriptions), R.drawable.ic_tile_subs) { CarSubscriptionsScreen(carContext) })
            items.addItem(item(carContext.getString(R.string.aa_feed), R.drawable.ic_tile_feed) { CarSubscriptionFeedScreen(carContext) })
            items.addItem(item(carContext.getString(R.string.aa_watch_later), R.drawable.ic_tile_later) { CarWatchLaterScreen(carContext) })
        } else {
            items.addItem(
                GridItem
                    .Builder()
                    .setTitle(carContext.getString(R.string.aa_phone_only_title))
                    .setText(carContext.getString(R.string.aa_phone_only_body))
                    .setImage(CarUi.icon(carContext, R.drawable.ic_tile_phone), GridItem.IMAGE_TYPE_LARGE)
                    .build(),
            )
        }
        return GridTemplate
            .Builder()
            .setTitle("YouTube")
            .setHeaderAction(Action.BACK)
            .setSingleList(items.build())
            .build()
    }

    private fun item(
        title: String,
        @DrawableRes icon: Int,
        next: () -> Screen,
    ): GridItem =
        GridItem
            .Builder()
            .setTitle(title)
            .setImage(CarUi.icon(carContext, icon), GridItem.IMAGE_TYPE_LARGE)
            .setOnClickListener { screenManager.push(next()) }
            .build()
}
