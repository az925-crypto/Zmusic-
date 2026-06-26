package com.zaaam.Ztube.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Metadata video di-denormalisasi ke tiap tabel (tanpa JOIN) — simpel & cukup
// untuk app ini.

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val watchedAt: Long,         // epoch millis, dipakai urut terbaru
    val playCount: Int = 1       // berapa kali dibuka — buat "Sering ditonton" (tracker lokal)
)

@Entity(tableName = "saved_video")
data class SavedVideoEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val savedAt: Long
)

@Entity(tableName = "liked_video")
data class LikedVideoEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val likedAt: Long
)

@Entity(tableName = "subscription")
data class SubscriptionEntity(
    @PrimaryKey val channelUrl: String,
    val name: String,
    val avatarUrl: String?,
    val subscribedAt: Long
)

@Entity(tableName = "playlist")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "playlist_item")
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val videoId: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val position: Int
)
