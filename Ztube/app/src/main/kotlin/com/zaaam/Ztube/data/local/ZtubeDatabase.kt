package com.zaaam.Ztube.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchHistoryEntity::class,
        SavedVideoEntity::class,
        LikedVideoEntity::class,
        SubscriptionEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ZtubeDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
