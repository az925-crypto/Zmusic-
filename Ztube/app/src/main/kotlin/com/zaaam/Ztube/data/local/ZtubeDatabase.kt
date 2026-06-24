package com.zaaam.Ztube.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchHistoryEntity::class,
        SavedVideoEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ZtubeDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
