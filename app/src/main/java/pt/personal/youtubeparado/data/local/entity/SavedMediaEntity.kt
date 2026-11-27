package pt.personal.youtubeparado.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

/** Fontes guardadas pelo utilizador (canais Twitch, streams/IPTV, vídeos do telemóvel). */
@Entity(tableName = "saved_media")
data class SavedMediaEntity(
    @PrimaryKey val id: String,
    val source: String,
    val title: String,
    val subtitle: String,
    val mediaUrl: String,
    val thumbnailUrl: String,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain() =
        VideoItem(
            videoId = id,
            title = title,
            channelTitle = subtitle,
            thumbnailUrl = thumbnailUrl,
            source = MediaSource.fromKey(source),
            mediaUrl = mediaUrl,
        )
}

fun VideoItem.toSavedEntity() =
    SavedMediaEntity(
        id = videoId,
        source = source.name,
        title = title,
        subtitle = channelTitle,
        mediaUrl = mediaUrl,
        thumbnailUrl = thumbnailUrl,
    )
