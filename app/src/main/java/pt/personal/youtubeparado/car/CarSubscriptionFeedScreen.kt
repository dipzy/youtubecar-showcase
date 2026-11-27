package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import pt.personal.youtubeparado.domain.model.VideoItem

class CarSubscriptionFeedScreen(carContext: CarContext) : CarVideoListScreen(carContext) {
    override val title = "Novidades"
    override val emptyMessage = "Sem novidades — inicia sessão no telemóvel"

    override suspend fun load(): Result<List<VideoItem>> = entryPoint.youTubeRepository().subscriptionFeed()
}
