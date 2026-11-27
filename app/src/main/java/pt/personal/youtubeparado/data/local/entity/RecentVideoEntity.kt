package pt.personal.youtubeparado.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import pt.personal.youtubeparado.domain.model.MediaSource

@Entity(tableName = "recent_videos")
data class RecentVideoEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val watchedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'YOUTUBE'") val source: String = MediaSource.YOUTUBE.name,
    @ColumnInfo(defaultValue = "''") val mediaUrl: String = "",
)
