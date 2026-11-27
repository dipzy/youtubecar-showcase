package pt.personal.youtubeparado.phone.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.prefs.PlaybackPrefs
import pt.personal.youtubeparado.domain.model.PlaybackUiState
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.phone.playback.PhonePlaybackEngine

@HiltViewModel
class ShellViewModel
@Inject
constructor(
    private val coordinator: PlaybackCoordinator,
    private val prefs: PlaybackPrefs,
    private val playbackEngine: PhonePlaybackEngine,
) : ViewModel() {
    val playback: StateFlow<PlaybackUiState> =
        coordinator.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaybackUiState())

    val onboardingComplete =
        prefs.onboardingComplete.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingComplete(true) }
    }

    fun togglePlayPause() {
        viewModelScope.launch {
            val willPlay = !coordinator.state.value.isPlaying
            if (willPlay) {
                coordinator.play()
                playbackEngine.play()
            } else {
                coordinator.pause()
                playbackEngine.pause()
            }
        }
    }

    fun playPrevious() {
        viewModelScope.launch { coordinator.previous() }
    }

    fun playNext() {
        viewModelScope.launch { coordinator.next() }
    }

    fun volumeUp() {
        viewModelScope.launch { coordinator.stepVolume(10) }
    }

    fun volumeDown() {
        viewModelScope.launch { coordinator.stepVolume(-10) }
    }

    fun setVolume(percent: Int) {
        viewModelScope.launch { coordinator.setVolumePercent(percent) }
    }
}