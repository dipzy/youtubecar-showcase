package pt.personal.youtubeparado.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pt.personal.youtubeparado.data.local.dao.RecentDao
import pt.personal.youtubeparado.data.local.entity.RecentVideoEntity
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

@Singleton
class RecentRepository
@Inject
constructor(
    private val recentDao: RecentDao,
) {
    fun observeRecent(): Flow<List<VideoItem>> =
        recentDao.observeRecent().map { list ->
            list.map { it.toDomain() }
        }

    suspend fun touch(video: VideoItem) {
        recentDao.upsert(
            RecentVideoEntity(
                videoId = video.videoId,
                title = video.title,
                channelTitle = video.channelTitle,
                thumbnailUrl = video.thumbnailUrl,
                source = video.source.name,
                mediaUrl = video.mediaUrl,
            ),
        )
        val all = recentDao.allOrdered()
        all.drop(30).forEach { recentDao.delete(it.videoId) }
    }

    private fun RecentVideoEntity.toDomain() =
        VideoItem(
            videoId = videoId,
            title = title,
            channelTitle = channelTitle,
            thumbnailUrl = thumbnailUrl,
            source = MediaSource.fromKey(source),
            mediaUrl = mediaUrl,
        )
}