package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        SongStatsEntity::class,
        LyricsEntity::class,
        HiddenFolderEntity::class,
        SavedQueueEntity::class,
        CreativeProjectEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun songStatsDao(): SongStatsDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun hiddenFolderDao(): HiddenFolderDao
    abstract fun savedQueueDao(): SavedQueueDao
    abstract fun creativeProjectDao(): CreativeProjectDao

    companion object {
        @Volatile
        private var INSTANCE: SonoraDatabase? = null

        fun getInstance(context: Context): SonoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonoraDatabase::class.java,
                    "sonora_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
