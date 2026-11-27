package pt.personal.youtubeparado.phone.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.remote.PlaylistItem
import pt.personal.youtubeparado.BuildConfig
import pt.personal.youtubeparado.data.prefs.PlaybackPrefs
import pt.personal.youtubeparado.data.repository.YouTubeRepository
import kotlinx.coroutines.flow.first
import pt.personal.youtubeparado.domain.model.SubscriptionChannel
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

enum class LibraryTab {
    Playlists,
    Subscriptions,
    WatchLater,
}

data class LibraryUiState(
    val tab: LibraryTab = LibraryTab.Playlists,
    val loading: Boolean = false,
    val error: String? = null,
    val needsGoogleSignIn: Boolean = false,
    val playlists: List<PlaylistItem> = emptyList(),
    val subscriptions: List<SubscriptionChannel> = emptyList(),
    val watchLater: List<VideoItem> = emptyList(),
    val expandedPlaylistId: String? = null,
    val playlistVideos: List<VideoItem> = emptyList(),
    val channelVideos: List<VideoItem> = emptyList(),
    val selectedChannelTitle: String? = null,
)

@HiltViewModel
class LibraryViewModel
@Inject
constructor(
    private val youTube: YouTubeRepository,
    private val coordinator: PlaybackCoordinator,
    private val prefs: PlaybackPrefs,
) : ViewModel() {
    val oauthConfigured = BuildConfig.GOOGLE_OAUTH_CLIENT_ID.isNotBlank()

    val apiConfigured = youTube.hasApiKey()
    private val _ui = MutableStateFlow(LibraryUiState())
    val ui: StateFlow<LibraryUiState> = _ui.asStateFlow()

    fun selectTab(tab: LibraryTab) {
        _ui.update { it.copy(tab = tab, error = null, needsGoogleSignIn = false) }
        when (tab) {
            LibraryTab.Playlists -> if (_ui.value.playlists.isEmpty()) loadPlaylists()
            LibraryTab.Subscriptions -> if (_ui.value.subscriptions.isEmpty()) loadSubscriptions()
            LibraryTab.WatchLater -> if (_ui.value.watchLater.isEmpty()) loadWatchLater()
        }
    }

    fun reloadCurrentTab() {
        when (_ui.value.tab) {
            LibraryTab.Playlists -> loadPlaylists(force = true)
            LibraryTab.Subscriptions -> loadSubscriptions(force = true)
            LibraryTab.WatchLater -> loadWatchLater(force = true)
        }
    }

    private suspend fun shouldBlockForLogin(): Boolean {
        if (!oauthConfigured) return false
        if (!youTube.hasApiKey()) return false
        val loggedIn = !prefs.oauthAccessToken.first().isNullOrBlank()
        if (!loggedIn) {
            _ui.update { it.copy(loading = false, needsGoogleSignIn = true, error = null) }
            return true
        }
        return false
    }

    private fun applyError(err: Throwable) {
        val msg = err.message.orEmpty()
        val needsLogin = msg.contains("sessão", ignoreCase = true) || msg.contains("login", ignoreCase = true)
        _ui.update {
            it.copy(
                loading = false,
                error = if (needsLogin) null else msg,
                needsGoogleSignIn = needsLogin,
            )
        }
    }

    fun loadPlaylists(force: Boolean = false) {
        viewModelScope.launch {
            if (!force && _ui.value.playlists.isNotEmpty()) return@launch
            _ui.update { it.copy(loading = true, error = null, needsGoogleSignIn = false) }
            if (!youTube.hasApiKey()) {
                _ui.update { it.copy(loading = false, error = "Falta YOUTUBE_API_KEY no APK (compila com local.properties).") }
                return@launch
            }
            if (shouldBlockForLogin()) return@launch
            youTube
                .myPlaylists()
                .onSuccess { list -> _ui.update { it.copy(loading = false, playlists = list, needsGoogleSignIn = false) } }
                .onFailure { err -> applyError(err) }
        }
    }

    fun loadSubscriptions(force: Boolean = false) {
        viewModelScope.launch {
            if (!force && _ui.value.subscriptions.isNotEmpty()) return@launch
            _ui.update { it.copy(loading = true, error = null, needsGoogleSignIn = false) }
            if (!youTube.hasApiKey()) {
                _ui.update { it.copy(loading = false, error = "Falta YOUTUBE_API_KEY no APK (compila com local.properties).") }
                return@launch
            }
            if (shouldBlockForLogin()) return@launch
            youTube
                .mySubscriptions()
                .onSuccess { list -> _ui.update { it.copy(loading = false, subscriptions = list, needsGoogleSignIn = false) } }
                .onFailure { err -> applyError(err) }
        }
    }

    fun loadWatchLater(force: Boolean = false) {
        viewModelScope.launch {
            if (!force && _ui.value.watchLater.isNotEmpty()) return@launch
            _ui.update { it.copy(loading = true, error = null, needsGoogleSignIn = false) }
            if (!youTube.hasApiKey()) {
                _ui.update { it.copy(loading = false, error = "Falta YOUTUBE_API_KEY no APK (compila com local.properties).") }
                return@launch
            }
            if (shouldBlockForLogin()) return@launch
            youTube
                .watchLaterVideos()
                .onSuccess { list -> _ui.update { it.copy(loading = false, watchLater = list, needsGoogleSignIn = false) } }
                .onFailure { err -> applyError(err) }
        }
    }

    fun openPlaylist(playlistId: String) {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, expandedPlaylistId = playlistId) }
            youTube
                .playlistVideos(playlistId)
                .onSuccess { videos -> _ui.update { it.copy(loading = false, playlistVideos = videos) } }
                .onFailure { err -> _ui.update { it.copy(loading = false, error = err.message) } }
        }
    }

    fun openChannel(channelId: String, title: String) {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, selectedChannelTitle = title) }
            youTube
                .latestFromChannel(channelId)
                .onSuccess { videos -> _ui.update { it.copy(loading = false, channelVideos = videos) } }
                .onFailure { err -> _ui.update { it.copy(loading = false, error = err.message) } }
        }
    }

    fun sendPlaylistToCar() {
        viewModelScope.launch {
            val videos = _ui.value.playlistVideos
            if (videos.isNotEmpty()) coordinator.setQueueForCar(videos)
        }
    }

    fun sendWatchLaterToCar() {
        viewModelScope.launch {
            val videos = _ui.value.watchLater
            if (videos.isNotEmpty()) coordinator.setQueueForCar(videos)
        }
    }

    fun sendChannelFeedToCar() {
        viewModelScope.launch {
            val videos = _ui.value.channelVideos
            if (videos.isNotEmpty()) coordinator.setQueueForCar(videos)
        }
    }

    fun addToCar(video: VideoItem) {
        viewModelScope.launch { coordinator.addToCarQueue(video) }
    }
}