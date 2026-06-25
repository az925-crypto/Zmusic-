package com.zaaam.Ztube.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    // ── Riwayat tontonan ────────────────────────────────────────────────
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: WatchHistoryEntity)

    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT :limit")
    fun historyFlow(limit: Int = 100): Flow<List<WatchHistoryEntity>>

    @Query("SELECT playCount FROM watch_history WHERE videoId = :videoId")
    suspend fun getPlayCount(videoId: String): Int?

    // "Sering ditonton" — tracker lokal (paling sering dibuka).
    @Query("SELECT * FROM watch_history ORDER BY playCount DESC, watchedAt DESC LIMIT :limit")
    fun mostWatchedFlow(limit: Int = 20): Flow<List<WatchHistoryEntity>>

    // Channel yang paling sering kamu tonton — buat rekomendasi personal.
    @Query("SELECT uploader FROM watch_history GROUP BY uploader ORDER BY SUM(playCount) DESC, MAX(watchedAt) DESC LIMIT :limit")
    suspend fun topUploaders(limit: Int): List<String>

    @Query("SELECT videoId FROM watch_history")
    suspend fun allWatchedIds(): List<String>

    @Query("DELETE FROM watch_history WHERE videoId = :videoId")
    suspend fun deleteHistory(videoId: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    // ── Simpan / bookmark ───────────────────────────────────────────────
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaved(item: SavedVideoEntity)

    @Query("DELETE FROM saved_video WHERE videoId = :videoId")
    suspend fun deleteSaved(videoId: String)

    @Query("SELECT * FROM saved_video ORDER BY savedAt DESC")
    fun savedFlow(): Flow<List<SavedVideoEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_video WHERE videoId = :videoId)")
    fun isSavedFlow(videoId: String): Flow<Boolean>

    // ── Playlist ────────────────────────────────────────────────────────
    @Insert
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlist WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_item WHERE playlistId = :playlistId")
    suspend fun deletePlaylistItems(playlistId: Long)

    @Query("SELECT * FROM playlist ORDER BY createdAt DESC")
    fun playlistsFlow(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_item WHERE playlistId = :playlistId AND videoId = :videoId")
    suspend fun removePlaylistItem(playlistId: Long, videoId: String)

    @Query("SELECT * FROM playlist_item WHERE playlistId = :playlistId ORDER BY position ASC")
    fun playlistItemsFlow(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query("SELECT COUNT(*) FROM playlist_item WHERE playlistId = :playlistId")
    suspend fun playlistItemCount(playlistId: Long): Int
}
