package pt.personal.youtubeparado.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import pt.personal.youtubeparado.data.local.entity.VideoEntity

@Dao
abstract class QueueDao {
    @Query("SELECT * FROM queue_videos ORDER BY queuePosition ASC")
    abstract fun observeQueue(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM queue_videos ORDER BY queuePosition ASC")
    abstract suspend fun getQueue(): List<VideoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<VideoEntity>)

    @Query("DELETE FROM queue_videos")
    abstract suspend fun clear()

    /** Substitui a fila inteira numa só transação (remover/reordenar não deixa itens órfãos). */
    @Transaction
    open suspend fun replaceAll(items: List<VideoEntity>) {
        clear()
        upsertAll(items)
    }
}
