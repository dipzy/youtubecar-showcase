package pt.personal.youtubeparado.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pt.personal.youtubeparado.data.local.entity.RecentVideoEntity

@Dao
interface RecentDao {
    @Query("SELECT * FROM recent_videos ORDER BY watchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<RecentVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentVideoEntity)

    @Query("SELECT * FROM recent_videos ORDER BY watchedAt DESC")
    suspend fun allOrdered(): List<RecentVideoEntity>

    @Query("DELETE FROM recent_videos WHERE videoId = :videoId")
    suspend fun delete(videoId: String)
}