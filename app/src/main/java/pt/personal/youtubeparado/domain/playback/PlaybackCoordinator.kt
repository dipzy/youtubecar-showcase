package pt.personal.youtubeparado.domain.playback

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.local.dao.QueueDao
import pt.personal.youtubeparado.data.local.entity.toQueueEntity
import pt.personal.youtubeparado.data.prefs.PlaybackPrefs
import pt.personal.youtubeparado.data.repository.RecentRepository
import pt.personal.youtubeparado.domain.model.DrivingMode
import pt.personal.youtubeparado.domain.model.PlaybackUiState
import pt.personal.youtubeparado.domain.model.VideoItem

@Singleton
class PlaybackCoordinator
@Inject
constructor(
    private val queueDao: QueueDao,
    private val prefs: PlaybackPrefs,
    private val recentRepository: RecentRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val drivingMode = MutableStateFlow(DrivingMode.UnknownBlocked)
    private val carSession = MutableStateFlow(false)
    private val carVideo = MutableStateFlow(false)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    init {
        scope.launch {
            combine(
                combine(
                    queueDao.observeQueue(),
                    prefs.currentIndex,
                    prefs.isPlaying,
                ) { entities, index, playing ->
                    Triple(entities, index, playing)
                },
                combine(prefs.volumePercent, drivingMode, carSession, carVideo) { volume, mode, carActive, video ->
                    CarMeta(volume, mode, carActive, video)
                },
            ) { playbackTriple, meta ->
                val (entities, index, playing) = playbackTriple
                val (volume, mode, carActive, videoOnCar) = meta
                val items = entities.map { it.toDomain() }
                val safeIndex = index.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                PlaybackUiState(
                    queue = items,
                    currentIndex = safeIndex,
                    isPlaying = playing,
                    volumePercent = volume,
                    drivingMode = mode,
                    carSessionActive = carActive,
                    carVideoActive = videoOnCar,
                )
            }.collect { _state.value = it }
        }
    }

    fun setDrivingMode(mode: DrivingMode) {
        drivingMode.value = mode
    }

    fun setCarSessionActive(active: Boolean) {
        carSession.value = active
    }

    /** true enquanto o ecrã do carro está a mostrar o vídeo — o leitor do telemóvel fica em silêncio. */
    fun setCarVideoActive(active: Boolean) {
        carVideo.value = active
    }

    private data class CarMeta(
        val volume: Int,
        val mode: DrivingMode,
        val carActive: Boolean,
        val videoOnCar: Boolean,
    )

    suspend fun setQueueForCar(items: List<VideoItem>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val entities =
            items.mapIndexed { index, video ->
                video.toQueueEntity(index)
            }
        queueDao.replaceAll(entities)
        prefs.setCurrentIndex(startIndex.coerceIn(0, items.lastIndex))
        items.getOrNull(startIndex)?.let { recentRepository.touch(it) }
    }

    suspend fun addToCarQueue(video: VideoItem) {
        val current = queueDao.getQueue()
        val merged =
            (current.map { it.toDomain() } + video).distinctBy { it.videoId }
        val entities =
            merged.mapIndexed { index, v ->
                v.toQueueEntity(index)
            }
        queueDao.upsertAll(entities)
        if (current.isEmpty()) prefs.setCurrentIndex(0)
        recentRepository.touch(video)
    }

    /** Junta à fila (se ainda não estiver), passa a ser o item atual e começa a tocar. */
    suspend fun playNow(video: VideoItem) {
        addToCarQueue(video)
        val index = queueDao.getQueue().indexOfFirst { it.videoId == video.videoId }
        if (index >= 0) prefs.setCurrentIndex(index)
        prefs.setPlaying(true)
    }

    suspend fun play() {
        prefs.setPlaying(true)
    }

    suspend fun pause() {
        prefs.setPlaying(false)
    }

    suspend fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    suspend fun setVolumePercent(percent: Int) {
        prefs.setVolumePercent(percent.coerceIn(0, 100))
    }

    suspend fun stepVolume(delta: Int) {
        val next = (_state.value.volumePercent + delta).coerceIn(0, 100)
        prefs.setVolumePercent(next)
    }

    suspend fun next() {
        val items = _state.value.queue
        if (items.isEmpty()) return
        val next = (_state.value.currentIndex + 1).coerceAtMost(items.lastIndex)
        prefs.setCurrentIndex(next)
    }

    suspend fun previous() {
        val prev = (_state.value.currentIndex - 1).coerceAtLeast(0)
        prefs.setCurrentIndex(prev)
    }

    suspend fun selectIndex(index: Int) {
        if (index !in _state.value.queue.indices) return
        prefs.setCurrentIndex(index)
        _state.value.queue.getOrNull(index)?.let { recentRepository.touch(it) }
    }

    suspend fun removeFromQueue(videoId: String) {
        val current = _state.value
        val filtered = current.queue.filter { it.videoId != videoId }
        if (filtered.size == current.queue.size) return
        persistQueue(filtered, adjustIndexAfterRemove(current.currentIndex, current.queue, videoId))
    }

    suspend fun moveQueueItem(index: Int, direction: Int) {
        if (direction == 0) return
        val list = _state.value.queue.toMutableList()
        val target = index + direction
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        var newIndex = _state.value.currentIndex
        when {
            newIndex == index -> newIndex = target
            direction > 0 && newIndex in (index + 1)..target -> newIndex--
            direction < 0 && newIndex in target until index -> newIndex++
        }
        persistQueue(list, newIndex)
    }

    private suspend fun persistQueue(items: List<VideoItem>, index: Int) {
        if (items.isEmpty()) {
            queueDao.clear()
            prefs.setCurrentIndex(0)
            prefs.setPlaying(false)
            return
        }
        val entities =
            items.mapIndexed { i, v ->
                v.toQueueEntity(i)
            }
        queueDao.replaceAll(entities)
        prefs.setCurrentIndex(index.coerceIn(0, items.lastIndex))
    }

    private fun adjustIndexAfterRemove(
        currentIndex: Int,
        queue: List<VideoItem>,
        removedId: String,
    ): Int {
        val removedIndex = queue.indexOfFirst { it.videoId == removedId }
        if (removedIndex < 0) return currentIndex
        return when {
            queue.size == 1 -> 0
            removedIndex < currentIndex -> currentIndex - 1
            removedIndex == currentIndex -> currentIndex.coerceAtMost(queue.size - 2)
            else -> currentIndex
        }.coerceAtLeast(0)
    }

}