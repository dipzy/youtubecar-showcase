package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.SearchTemplate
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
import pt.personal.youtubeparado.di.CarEntryPoint
import pt.personal.youtubeparado.domain.model.VideoItem

class CarSearchScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val entryPoint =
        EntryPointAccessors.fromApplication(carContext.applicationContext, CarEntryPoint::class.java)

    private var results: List<VideoItem> = emptyList()
    private var message: String? = null
    private var lastQuery: String = ""
    private var loading = false

    init {
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) = scope.cancel()
            },
        )
    }

    private fun search(query: String) {
        if (query.isBlank()) return
        if (BuildConfig.YOUTUBE_API_KEY.isBlank()) {
            message = "Defina YOUTUBE_API_KEY em local.properties"
            invalidate()
            return
        }
        loading = true
        invalidate()
        scope.launch {
            entryPoint
                .youTubeRepository()
                .search(query)
                .onSuccess {
                    results = it
                    message = if (it.isEmpty()) "Sem resultados" else null
                }.onFailure {
                    results = emptyList()
                    message = it.message ?: "Erro na pesquisa"
                }
            loading = false
            invalidate()
            CarImages.preload(carContext, results) { invalidate() }
        }
    }

    override fun onGetTemplate(): Template {
        val builder =
            SearchTemplate
                .Builder(
                    object : SearchTemplate.SearchCallback {
                        override fun onSearchTextChanged(searchText: String) {
                            lastQuery = searchText
                        }

                        override fun onSearchSubmitted(searchText: String) {
                            lastQuery = searchText
                            search(searchText)
                        }
                    },
                ).setHeaderAction(Action.BACK)
                .setInitialSearchText(lastQuery)
                .setSearchHint("Pesquisar no YouTube")
                .setShowKeyboardByDefault(results.isEmpty() && message == null)

        if (loading) return builder.setLoading(true).build()

        val list = ItemList.Builder()
        message?.let { list.addItem(CarUi.messageRow(it)) }
        results.take(CarImages.MAX_PER_LIST).forEach { video ->
            list.addItem(
                CarUi.videoRow(carContext, video, CarImages.cached(video)) {
                    scope.launch {
                        entryPoint.playbackCoordinator().playNow(video)
                        screenManager.push(CarPlayerScreen(carContext))
                    }
                },
            )
        }
        return builder.setItemList(list.build()).build()
    }
}
