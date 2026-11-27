package pt.personal.youtubeparado.car

import androidx.car.app.CarContext
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

/** Fontes guardadas no telemóvel: "Canais e streams" (Twitch + IPTV) ou "Vídeos do telemóvel". */
class CarSavedMediaScreen(
    carContext: CarContext,
    private val kind: Kind,
) : CarVideoListScreen(carContext) {
    enum class Kind(val title: String, val empty: String, val sources: Array<MediaSource>) {
        LIVE("Canais e streams", "Adiciona canais no telemóvel → Fontes", arrayOf(MediaSource.TWITCH, MediaSource.STREAM)),
        PHONE("Vídeos do telemóvel", "Escolhe vídeos no telemóvel → Fontes", arrayOf(MediaSource.LOCAL)),
    }

    override val title get() = kind.title
    override val emptyMessage get() = kind.empty

    // Canais em direto não fazem sentido em fila; os vídeos do telemóvel sim.
    override val playAllLabel: String? get() = if (kind == Kind.PHONE) "Reproduzir tudo" else null

    override suspend fun load(): Result<List<VideoItem>> =
        runCatching { entryPoint.savedMediaRepository().bySources(*kind.sources) }

    override fun onVideoSelected(index: Int) {
        if (kind == Kind.PHONE) return super.onVideoSelected(index)
        val item = videos.getOrNull(index) ?: return
        scope.launch {
            coordinator.playNow(item)
            screenManager.push(CarPlayerScreen(carContext))
        }
    }
}
