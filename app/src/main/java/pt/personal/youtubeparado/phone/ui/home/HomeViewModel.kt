package pt.personal.youtubeparado.phone.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.repository.RecentRepository
import pt.personal.youtubeparado.data.repository.VideoMetadataRepository
import pt.personal.youtubeparado.data.repository.YouTubeRepository
import pt.personal.youtubeparado.domain.model.PlaybackUiState
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.domain.UserNoticeBus
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.media.MediaLinks

@HiltViewModel
class HomeViewModel
@Inject
constructor(
    private val coordinator: PlaybackCoordinator,
    private val youTube: YouTubeRepository,
    private val metadata: VideoMetadataRepository,
    recentRepository: RecentRepository,
    userNoticeBus: UserNoticeBus,
) : ViewModel() {
    val apiConfigured = youTube.hasApiKey()

    val playback: StateFlow<PlaybackUiState> =
        coordinator.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaybackUiState())

    val recent: StateFlow<List<VideoItem>> =
        recentRepository.observeRecent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val carQueueLabel: StateFlow<String> =
        playback
            .map { state ->
                val current = state.current
                if (current == null) "Nada escolhido para o carro" else "No carro: ${current.title}"
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Nada escolhido para o carro")

    private val _subscriptionFeed = MutableStateFlow<List<VideoItem>>(emptyList())
    val subscriptionFeed: StateFlow<List<VideoItem>> = _subscriptionFeed.asStateFlow()

    private val _feedError = MutableStateFlow<String?>(null)
    val feedError: StateFlow<String?> = _feedError.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    fun clearUserMessage() {
        _userMessage.value = null
    }

    init {
        viewModelScope.launch {
            userNoticeBus.notices.collect { _userMessage.value = it }
        }
    }

    fun refreshSubscriptionFeed() {
        viewModelScope.launch {
            youTube
                .subscriptionFeed()
                .onSuccess { _subscriptionFeed.value = it; _feedError.value = null }
                .onFailure { _feedError.value = it.message }
        }
    }

    fun sendToCar(video: VideoItem) {
        viewModelScope.launch {
            val enriched = metadata.enrich(video).getOrElse { video }
            coordinator.addToCarQueue(enriched)
            _userMessage.value = queueAddedMessage(coordinator.state.value.queue.size, enriched.title)
        }
    }

    fun removeFromQueue(videoId: String) {
        viewModelScope.launch {
            coordinator.removeFromQueue(videoId)
            _userMessage.value = "Vídeo removido da fila."
        }
    }

    fun moveQueueItem(index: Int, direction: Int) {
        viewModelScope.launch { coordinator.moveQueueItem(index, direction) }
    }

    private fun queueAddedMessage(queueSize: Int, title: String): String =
        "«${title.take(48)}» na fila · $queueSize no total."

    fun submitUrlForCar(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            _userMessage.value = "Cola primeiro uma ligação no campo acima."
            return
        }
        val parsed = MediaLinks.parseStrict(trimmed)
        if (parsed == null) {
            _userMessage.value =
                "Ligação não reconhecida. Exemplos: https://youtu.be/dQw4w9WgXcQ, twitch.tv/canal ou um link .m3u8"
            return
        }
        viewModelScope.launch {
            val enriched = metadata.enrich(parsed).getOrElse { parsed }
            coordinator.addToCarQueue(enriched)
            _userMessage.value = queueAddedMessage(coordinator.state.value.queue.size, enriched.title)
        }
    }

    fun sendFeedToCar() {
        viewModelScope.launch {
            val feed = _subscriptionFeed.value
            if (feed.isNotEmpty()) coordinator.setQueueForCar(feed)
        }
    }

    fun playQueueIndex(index: Int) {
        viewModelScope.launch {
            coordinator.selectIndex(index)
            coordinator.play()
        }
    }

    fun playOnPhone() {
        viewModelScope.launch { coordinator.play() }
    }

    fun pauseOnPhone() {
        viewModelScope.launch { coordinator.pause() }
    }
}