package pt.personal.youtubeparado.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

@Entity(tableName = "queue_videos")
data class VideoEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val queuePosition: Int,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'YOUTUBE'") val source: String = MediaSource.YOUTUBE.name,
    @ColumnInfo(defaultValue = "''") val mediaUrl: String = "",
) {
    fun toDomain() =
        VideoItem(
            videoId = videoId,
            title = title,
            channelTitle = channelTitle,
            thumbnailUrl = thumbnailUrl,
            source = MediaSource.fromKey(source),
            mediaUrl = mediaUrl,
        )
}

fun VideoItem.toQueueEntity(position: Int) =
    VideoEntity(
        videoId = videoId,
        title = title,
        channelTitle = channelTitle,
        thumbnailUrl = thumbnailUrl,
        queuePosition = position,
        source = source.name,
        mediaUrl = mediaUrl,
    )
