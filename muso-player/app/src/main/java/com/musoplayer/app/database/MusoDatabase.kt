package com.musoplayer.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        FavoriteEntity::class,
        ArtworkEntity::class,
        PlaybackHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MusoDatabase : RoomDatabase() {

    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun artworkDao(): ArtworkDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: MusoDatabase? = null

        fun getInstance(context: Context): MusoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusoDatabase::class.java,
                    "muso.db",
                ).build().also { instance = it }
            }
    }
}
