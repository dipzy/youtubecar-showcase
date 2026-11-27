package pt.personal.youtubeparado.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pt.personal.youtubeparado.data.local.entity.SavedMediaEntity

@Dao
interface SavedMediaDao {
    @Query("SELECT * FROM saved_media ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<SavedMediaEntity>>

    @Query("SELECT * FROM saved_media WHERE source IN (:sources) ORDER BY addedAt DESC")
    suspend fun bySources(sources: List<String>): List<SavedMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SavedMediaEntity>)

    @Query("DELETE FROM saved_media WHERE id = :id")
    suspend fun delete(id: String)
}
