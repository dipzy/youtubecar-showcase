package pt.personal.youtubeparado.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.phone.playback.PhonePlaybackEngine

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PlaybackEntryPoint {
    fun playbackCoordinator(): PlaybackCoordinator

    fun phonePlaybackEngine(): PhonePlaybackEngine
}