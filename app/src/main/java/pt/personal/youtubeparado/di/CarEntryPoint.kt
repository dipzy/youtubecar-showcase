package pt.personal.youtubeparado.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.personal.youtubeparado.data.repository.SavedMediaRepository
import pt.personal.youtubeparado.data.repository.YouTubeRepository
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.phone.playback.PhonePlaybackEngine

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CarEntryPoint {
    fun playbackCoordinator(): PlaybackCoordinator

    fun phonePlaybackEngine(): PhonePlaybackEngine

    fun youTubeRepository(): YouTubeRepository

    fun savedMediaRepository(): SavedMediaRepository
}