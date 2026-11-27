package pt.personal.youtubeparado.phone.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.repository.YouTubeRepository
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<VideoItem> = emptyList(),
)

@HiltViewModel
class SearchViewModel
@Inject
constructor(
    private val youTube: YouTubeRepository,
    private val coordinator: PlaybackCoordinator,
) : ViewModel() {
    private val _ui = MutableStateFlow(SearchUiState())
    val ui: StateFlow<SearchUiState> = _ui.asStateFlow()

    fun onQueryChange(value: String) {
        _ui.update { it.copy(query = value) }
    }

    fun search() {
        val q = _ui.value.query.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            youTube
                .search(q)
                .onSuccess { list -> _ui.update { it.copy(loading = false, results = list) } }
                .onFailure { err -> _ui.update { it.copy(loading = false, error = err.message, results = emptyList()) } }
        }
    }

    fun addToCar(video: VideoItem) {
        viewModelScope.launch { coordinator.addToCarQueue(video) }
    }
}