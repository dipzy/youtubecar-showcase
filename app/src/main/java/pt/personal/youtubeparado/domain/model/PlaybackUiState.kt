package pt.personal.youtubeparado.domain.model

data class PlaybackUiState(
    val queue: List<VideoItem> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val drivingMode: DrivingMode = DrivingMode.UnknownBlocked,
    val carSessionActive: Boolean = false,
    val volumePercent: Int = 100,
    /** O vídeo está visível no ecrã do Android Auto (carro parado). */
    val carVideoActive: Boolean = false,
) {
    val current: VideoItem? = queue.getOrNull(currentIndex)
    val hasNext: Boolean = currentIndex < queue.lastIndex
    val hasPrevious: Boolean = currentIndex > 0
}