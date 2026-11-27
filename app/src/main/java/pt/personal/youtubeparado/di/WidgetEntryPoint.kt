package pt.personal.youtubeparado.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun playbackCoordinator(): PlaybackCoordinator
}