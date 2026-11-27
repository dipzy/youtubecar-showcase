package pt.personal.youtubeparado.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import pt.personal.youtubeparado.data.local.dao.QueueDao
import pt.personal.youtubeparado.data.local.dao.RecentDao
import pt.personal.youtubeparado.data.local.dao.SavedMediaDao
import pt.personal.youtubeparado.data.local.entity.RecentVideoEntity
import pt.personal.youtubeparado.data.local.entity.SavedMediaEntity
import pt.personal.youtubeparado.data.local.entity.VideoEntity

@Database(
    entities = [VideoEntity::class, RecentVideoEntity::class, SavedMediaEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun queueDao(): QueueDao

    abstract fun recentDao(): RecentDao

    abstract fun savedMediaDao(): SavedMediaDao

    companion object {
        /** v3: fontes além do YouTube (colunas source/mediaUrl) + tabela saved_media. Mantém a fila e os recentes. */
        val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    listOf("queue_videos", "recent_videos").forEach { table ->
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'YOUTUBE'")
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `mediaUrl` TEXT NOT NULL DEFAULT ''")
                    }
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `saved_media` (" +
                            "`id` TEXT NOT NULL, `source` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                            "`subtitle` TEXT NOT NULL, `mediaUrl` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, " +
                            "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                    )
                }
            }
    }
}
