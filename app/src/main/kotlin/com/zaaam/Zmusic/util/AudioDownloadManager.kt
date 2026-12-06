package com.zaaam.Zmusic.util

import android.content.Context
import com.zaaam.Zmusic.data.SettingsRepository
import com.zaaam.Zmusic.data.local.SongDao
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.model.entity.toEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(val progress: Float = 0f) : DownloadState()
    object Done : DownloadState()
    data class Error(val message: String) : DownloadState()
}

@Singleton
class AudioDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val songDao: SongDao,
    private val settingsRepository: SettingsRepository,
    // FIX BUG #3: Inject shared OkHttpClient dari AppModule (@Singleton).
    // Sebelumnya AudioDownloadManager membuat OkHttpClient sendiri → connection pool
    // terpisah dari NewPipeDownloader dan LyricsRepository → saat download dan
    // streaming terjadi bersamaan, pool bisa exhausted → timeout → stream error →
    // musik berhenti. newBuilder() di sini hanya override readTimeout untuk download
    // tanpa membuat connection pool baru.
    sharedHttpClient: OkHttpClient
) {
    private val client = sharedHttpClient.newBuilder()
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()

    fun getState(songId: String): DownloadState =
        _states.value[songId] ?: if (isDownloaded(songId)) DownloadState.Done else DownloadState.Idle

    fun isDownloaded(songId: String): Boolean {
        val file = getFile(songId)
        return file.exists() && file.length() > 0
    }

    private fun getFile(songId: String): File =
        File(context.filesDir, "audio_$songId.m4a")

    /** Total bytes used by all downloaded audio files. */
    fun getStorageUsedBytes(): Long =
        context.filesDir
            .listFiles { f -> f.name.startsWith("audio_") && f.name.endsWith(".m4a") }
            ?.sumOf { it.length() } ?: 0L

    /** Human-readable storage usage string, e.g. "124 MB". */
    fun getStorageUsedLabel(): String {
        val bytes = getStorageUsedBytes()
        return when {
            bytes < 1024 * 1024      -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else                       -> String.format("%.1f GB", bytes / (1024f * 1024f * 1024f))
        }
    }

    /** Returns true if adding estimatedBytes would exceed the user-set cache limit. */
    private fun wouldExceedLimit(estimatedBytes: Long): Boolean {
        val limitBytes = settingsRepository.getMaxCacheMb().toLong() * 1024L * 1024L
        return getStorageUsedBytes() + estimatedBytes > limitBytes
    }

    // FIX #13: Cancel-safe + atomic download — tulis ke .tmp dulu, cek ukuran, lalu rename
    suspend fun download(
        song: Song,
        getStreamUrl: suspend (String) -> String
    ) = withContext(Dispatchers.IO) {

        // Klaim status Downloading secara atomik agar tidak terjadi race download ganda
        var alreadyDownloading = false
        _states.update { currentMap ->
            if (currentMap[song.id] is DownloadState.Downloading) {
                alreadyDownloading = true
                currentMap
            } else {
                alreadyDownloading = false
                currentMap.toMutableMap().apply { put(song.id, DownloadState.Downloading(0f)) }
            }
        }
        if (alreadyDownloading) return@withContext

        if (isDownloaded(song.id)) {
            songDao.insertOrIgnore(song.toEntity())
            songDao.updateLocalPath(song.id, getFile(song.id).absolutePath)
            setState(song.id, DownloadState.Done)
            return@withContext
        }

        // ── Cek cache limit sebelum mulai download ─────────────────────────
        // Estimasi kasar: rata-rata lagu YouTube ~5 MB
        val estimatedSizeBytes = 5L * 1024L * 1024L
        if (wouldExceedLimit(estimatedSizeBytes)) {
            setState(song.id, DownloadState.Error(
                "Penyimpanan penuh. Hapus beberapa lagu atau naikkan batas di Pengaturan."
            ))
            return@withContext
        }

        val file = getFile(song.id)
        val tmpFile = File(context.filesDir, "audio_${song.id}.m4a.tmp")
        try {
            val streamUrl = getStreamUrl(song.id)
            val request = Request.Builder().url(streamUrl).build()
            val call = client.newCall(request)
            val cancelHandle = currentCoroutineContext().job.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }

            var totalBytes = -1L
            var totalRead = 0L
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        setState(song.id, DownloadState.Error("Gagal download: ${response.code}"))
                        return@withContext
                    }

                    totalBytes = response.body?.contentLength() ?: -1L

                    response.body?.byteStream()?.use { input ->
                        tmpFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var bytesRead: Int

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                currentCoroutineContext().ensureActive()
                                output.write(buffer, 0, bytesRead)
                                totalRead += bytesRead
                                if (totalBytes > 0) {
                                    val progress = (totalRead.toFloat() / totalBytes).coerceIn(0f, 1f)
                                    setState(song.id, DownloadState.Downloading(progress))
                                }
                            }
                        }
                    }
                }
            } finally {
                cancelHandle.dispose()
            }

            if (!tmpFile.exists() || tmpFile.length() == 0L || (totalBytes > 0L && totalRead < totalBytes)) {
                tmpFile.delete()
                setState(song.id, DownloadState.Error("Download tidak lengkap, coba lagi"))
                return@withContext
            }

            if (file.exists()) file.delete()
            if (!tmpFile.renameTo(file)) {
                tmpFile.delete()
                setState(song.id, DownloadState.Error("Gagal menyimpan file audio"))
                return@withContext
            }

            songDao.insertOrIgnore(song.toEntity())
            songDao.updateLocalPath(song.id, file.absolutePath)
            setState(song.id, DownloadState.Done)

        } catch (e: CancellationException) {
            // FIX #13: Cleanup partial file saat coroutine di-cancel
            if (tmpFile.exists()) tmpFile.delete()
            setState(song.id, DownloadState.Idle)
            throw e
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            setState(song.id, DownloadState.Error("Download gagal: ${e.message}"))
        }
    }

    fun deleteDownload(songId: String) {
        val file = getFile(songId)
        if (file.exists()) file.delete()
        setState(songId, DownloadState.Idle)
    }

    private fun setState(songId: String, state: DownloadState) {
        _states.update { currentMap ->
            currentMap.toMutableMap().apply { put(songId, state) }
        }
    }
}
