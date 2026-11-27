package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import pt.personal.youtubeparado.domain.model.VideoItem

class CarSubscriptionVideosScreen(
    carContext: CarContext,
    private val channelId: String,
    private val channelTitle: String,
) : CarVideoListScreen(carContext) {
    override val title get() = channelTitle
    override val emptyMessage = "Sem vídeos recentes"

    override suspend fun load(): Result<List<VideoItem>> = entryPoint.youTubeRepository().latestFromChannel(channelId)
}
