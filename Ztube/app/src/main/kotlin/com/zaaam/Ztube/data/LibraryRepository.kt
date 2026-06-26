package com.zaaam.Ztube.data

import com.zaaam.Ztube.data.local.LibraryDao
import com.zaaam.Ztube.data.local.LikedVideoEntity
import com.zaaam.Ztube.data.local.PlaylistEntity
import com.zaaam.Ztube.data.local.PlaylistItemEntity
import com.zaaam.Ztube.data.local.SavedVideoEntity
import com.zaaam.Ztube.data.local.SubscriptionEntity
import com.zaaam.Ztube.data.local.WatchHistoryEntity
import com.zaaam.Ztube.model.Video
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val dao: LibraryDao
) {
    // ── Riwayat ─────────────────────────────────────────────────────────
    suspend fun recordWatch(video: Video) {
        val count = (dao.getPlayCount(video.id) ?: 0) + 1
        dao.upsertHistory(
            WatchHistoryEntity(
                videoId = video.id,
                title = video.title,
                uploader = video.uploader,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                watchedAt = System.currentTimeMillis(),
                playCount = count
            )
        )
    }

    fun history(limit: Int = 100): Flow<List<Video>> =
        dao.historyFlow(limit).map { list -> list.map { it.toVideo() } }

    /** "Sering ditonton" — tracker lokal, urut paling sering dibuka. */
    fun mostWatched(limit: Int = 20): Flow<List<Video>> =
        dao.mostWatchedFlow(limit).map { list -> list.map { it.toVideo() } }

    suspend fun deleteHistory(videoId: String) = dao.deleteHistory(videoId)
    suspend fun clearHistory() = dao.clearHistory()

    /** Channel yang paling sering ditonton — seed rekomendasi personal. */
    suspend fun topUploaders(limit: Int = 3): List<String> = dao.topUploaders(limit)

    /** Semua videoId yang sudah ditonton — buat exclude dari rekomendasi. */
    suspend fun watchedIds(): Set<String> = dao.allWatchedIds().toSet()

    // ── Simpan / bookmark ───────────────────────────────────────────────
    suspend fun save(video: Video) {
        dao.insertSaved(
            SavedVideoEntity(
                videoId = video.id,
                title = video.title,
                uploader = video.uploader,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun unsave(videoId: String) = dao.deleteSaved(videoId)
    fun saved(): Flow<List<Video>> = dao.savedFlow().map { list -> list.map { it.toVideo() } }
    fun isSaved(videoId: String): Flow<Boolean> = dao.isSavedFlow(videoId)

    // ── Suka / Liked (lokal) ────────────────────────────────────────────
    suspend fun like(video: Video) {
        dao.insertLiked(
            LikedVideoEntity(
                videoId = video.id, title = video.title, uploader = video.uploader,
                thumbnailUrl = video.thumbnailUrl, durationSeconds = video.durationSeconds,
                likedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun unlike(videoId: String) = dao.deleteLiked(videoId)
    fun liked(): Flow<List<Video>> = dao.likedFlow().map { list -> list.map { it.toVideo() } }
    fun isLiked(videoId: String): Flow<Boolean> = dao.isLikedFlow(videoId)

    // ── Langganan / Subscription (lokal) ────────────────────────────────
    suspend fun subscribe(channelUrl: String, name: String, avatarUrl: String?) {
        dao.subscribe(SubscriptionEntity(channelUrl, name, avatarUrl, System.currentTimeMillis()))
    }

    suspend fun unsubscribe(channelUrl: String) = dao.unsubscribe(channelUrl)
    fun subscriptions(): Flow<List<SubscriptionEntity>> = dao.subscriptionsFlow()
    suspend fun subscriptionsOnce(): List<SubscriptionEntity> = dao.subscriptionsOnce()
    fun isSubscribed(channelUrl: String): Flow<Boolean> = dao.isSubscribedFlow(channelUrl)

    // ── Playlist ────────────────────────────────────────────────────────
    suspend fun createPlaylist(name: String): Long =
        dao.createPlaylist(PlaylistEntity(name = name, createdAt = System.currentTimeMillis()))

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistItems(playlistId)
        dao.deletePlaylist(playlistId)
    }

    fun playlists(): Flow<List<PlaylistEntity>> = dao.playlistsFlow()

    suspend fun addToPlaylist(playlistId: Long, video: Video) {
        val position = dao.playlistItemCount(playlistId)
        dao.addPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                videoId = video.id,
                title = video.title,
                uploader = video.uploader,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                position = position
            )
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, videoId: String) =
        dao.removePlaylistItem(playlistId, videoId)

    fun playlistItems(playlistId: Long): Flow<List<Video>> =
        dao.playlistItemsFlow(playlistId).map { list -> list.map { it.toVideo() } }
}

private fun WatchHistoryEntity.toVideo() =
    Video(videoId, title, uploader, thumbnailUrl, durationSeconds)

private fun SavedVideoEntity.toVideo() =
    Video(videoId, title, uploader, thumbnailUrl, durationSeconds)

private fun PlaylistItemEntity.toVideo() =
    Video(videoId, title, uploader, thumbnailUrl, durationSeconds)

private fun LikedVideoEntity.toVideo() =
    Video(videoId, title, uploader, thumbnailUrl, durationSeconds)
