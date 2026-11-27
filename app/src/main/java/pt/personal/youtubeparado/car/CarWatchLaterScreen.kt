package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import pt.personal.youtubeparado.domain.model.VideoItem

class CarWatchLaterScreen(carContext: CarContext) : CarVideoListScreen(carContext) {
    override val title = "Ver mais tarde"
    override val emptyMessage = "Lista vazia — inicia sessão no telemóvel"

    override suspend fun load(): Result<List<VideoItem>> = entryPoint.youTubeRepository().watchLaterVideos()
}
