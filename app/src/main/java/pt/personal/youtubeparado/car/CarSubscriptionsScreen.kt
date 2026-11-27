package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.BuildConfig
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.di.CarEntryPoint
import pt.personal.youtubeparado.domain.model.SubscriptionChannel
import pt.personal.youtubeparado.domain.model.VideoItem

class CarSubscriptionsScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val entryPoint =
        EntryPointAccessors.fromApplication(carContext.applicationContext, CarEntryPoint::class.java)

    private var channels: List<SubscriptionChannel> = emptyList()
    private var error: String? = null
    private var loading = true

    init {
        scope.launch {
            if (BuildConfig.YOUTUBE_API_KEY.isBlank()) {
                error = "YOUTUBE_API_KEY em falta"
            } else {
                entryPoint
                    .youTubeRepository()
                    .mySubscriptions()
                    .onSuccess { channels = it }
                    .onFailure { error = it.message ?: "Erro ao carregar" }
            }
            loading = false
            invalidate()
            CarImages.preload(carContext, channels.map(::asImageKey)) { invalidate() }
        }
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) = scope.cancel()
            },
        )
    }

    private fun asImageKey(ch: SubscriptionChannel) =
        VideoItem(videoId = "channel:${ch.channelId}", title = ch.title, thumbnailUrl = ch.thumbnailUrl)

    override fun onGetTemplate(): Template {
        val builder =
            ListTemplate
                .Builder()
                .setTitle("Subscrições")
                .setHeaderAction(Action.BACK)
        if (loading) return builder.setLoading(true).build()

        val list = ItemList.Builder()
        when {
            error != null -> list.addItem(CarUi.messageRow(error!!))
            channels.isEmpty() -> list.addItem(CarUi.messageRow("Sem subscrições — inicia sessão no telemóvel"))
            else -> {
                val limit =
                    runCatching {
                        carContext.getCarService(ConstraintManager::class.java).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
                    }.getOrDefault(6)
                channels.take(limit).forEach { ch ->
                    val image =
                        CarImages.cached(asImageKey(ch))?.let(CarUi::bitmapIcon)
                            ?: CarUi.icon(carContext, R.drawable.ic_tile_subs)
                    list.addItem(
                        Row
                            .Builder()
                            .setTitle(ch.title)
                            .setImage(image, Row.IMAGE_TYPE_LARGE)
                            .setBrowsable(true)
                            .setOnClickListener {
                                screenManager.push(CarSubscriptionVideosScreen(carContext, ch.channelId, ch.title))
                            }.build(),
                    )
                }
            }
        }
        return builder.setSingleList(list.build()).build()
    }
}
