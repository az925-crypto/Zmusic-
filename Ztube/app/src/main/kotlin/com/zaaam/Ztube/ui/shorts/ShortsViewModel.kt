package com.zaaam.Ztube.ui.shorts

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.zaaam.Ztube.data.AppPrefs
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.Video
import com.zaaam.Ztube.model.VideoStreams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(UnstableApi::class)
@HiltViewModel
class ShortsViewModel @Inject constructor(
    application: Application,
    private val repository: VideoRepository,
    private val prefs: AppPrefs
) : AndroidViewModel(application) {

    // Player TERPISAH dari player utama (Shorts berdiri sendiri).
    val player: ExoPlayer = ExoPlayer.Builder(application).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
        playWhenReady = true
    }

    private val _shorts = MutableStateFlow<List<Video>>(emptyList())
    val shorts: StateFlow<List<Video>> = _shorts.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private var currentIndex = -1
    private var loadingMore = false
    private var refreshing = false
    private var builtAtWatchCount = -1   // jumlah riwayat saat feed terakhir dibangun

    // Cache hasil getStreams biar swipe tak load dari nol (sumber utama "delay").
    // videoId -> VideoStreams. Dibatasi kecil (LRU sederhana) biar hemat memori.
    private val streamCache = object : LinkedHashMap<String, VideoStreams>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VideoStreams>?) = size > 10
    }
    private val prefetching = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private val httpFactory = DefaultHttpDataSource.Factory()

    init {
        viewModelScope.launch {
            _loading.value = true
            repository.resetFypSession()          // mulai sesi FYP baru tiap buka
            _shorts.value = repository.getShorts()
            builtAtWatchCount = repository.watchedCount()
            _loading.value = false
            if (_shorts.value.isNotEmpty()) playAt(0)
        }
    }

    /** Ambil stream (pakai cache kalau ada). */
    private suspend fun streamsFor(videoId: String): VideoStreams {
        synchronized(streamCache) { streamCache[videoId] }?.let { return it }
        val s = repository.getStreams(videoId)
        synchronized(streamCache) { streamCache[videoId] = s }
        return s
    }

    /** Prefetch stream video-video TETANGGA (depan) di latar — biar swipe instan. */
    private fun prefetchAround(index: Int) {
        val list = _shorts.value
        // prefetch 2 video ke depan (arah scroll normal)
        for (offset in 1..2) {
            val i = index + offset
            val id = list.getOrNull(i)?.id ?: continue
            val cached = synchronized(streamCache) { streamCache.containsKey(id) }
            if (cached || id in prefetching) continue
            prefetching.add(id)
            viewModelScope.launch {
                try { streamsFor(id) }
                catch (e: Exception) { Log.w("ZtubeShorts", "prefetch $id gagal: ${e.message}") }
                finally { prefetching.remove(id) }
            }
        }
    }

    /**
     * Dipanggil saat tab Shorts kembali aktif. Rebuild feed HANYA kalau ada tontonan
     * baru sejak terakhir dibangun (biar FYP nyusul selera) DAN user masih di atas
     * (biar nggak ganggu scroll yang lagi jalan).
     */
    fun maybeRefresh(atTop: Boolean) {
        if (refreshing || !atTop) return
        viewModelScope.launch {
            val now = repository.watchedCount()
            if (now == builtAtWatchCount) return@launch   // nggak ada tontonan baru
            refreshing = true
            try {
                repository.resetFypSession()
                val fresh = repository.getShorts()
                if (fresh.isNotEmpty()) {
                    _shorts.value = fresh
                    currentIndex = -1
                    playAt(0)
                }
                builtAtWatchCount = now
            } catch (e: Exception) {
                Log.e("ZtubeShorts", "maybeRefresh gagal", e)
            } finally {
                refreshing = false
            }
        }
    }

    /** Dipanggil dari UI saat scroll mendekati ujung — tambah video baru (FYP terus mengalir). */
    fun loadMoreIfNeeded(currentPosition: Int) {
        val list = _shorts.value
        if (loadingMore) return
        // Trigger saat tinggal 3 video lagi menuju ujung
        if (currentPosition >= list.size - 3) {
            loadingMore = true
            viewModelScope.launch {
                try {
                    val more = repository.getMoreFyp()
                    if (more.isNotEmpty()) {
                        // gabung + dedup biar tak ada video kembar di feed
                        val existing = _shorts.value.map { it.id }.toSet()
                        _shorts.value = _shorts.value + more.filter { it.id !in existing }
                    }
                } catch (e: Exception) {
                    Log.e("ZtubeShorts", "loadMore gagal", e)
                } finally {
                    loadingMore = false
                }
            }
        }
    }

    fun playAt(index: Int) {
        val list = _shorts.value
        if (index !in list.indices || index == currentIndex) return
        currentIndex = index
        viewModelScope.launch {
            try {
                val streams = streamsFor(list[index].id)     // pakai cache → instan kalau sudah di-prefetch
                val source = buildSource(streams) ?: run {
                    Log.w("ZtubeShorts", "playAt $index: tak ada stream tersedia")
                    return@launch
                }
                player.setMediaSource(source)
                player.prepare()
                player.playWhenReady = true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ZtubeShorts", "playAt $index gagal", e)
            }
        }
        prefetchAround(index)                                 // siapkan video berikutnya di latar
    }

    // Kualitas HD: ambil resolusi TERTINGGI yang tersedia (qualities urut tinggi→rendah),
    // bukan cap 1080 yang malah nge-downscale Shorts PORTRAIT (tinggi piksel besar, mis.
    // 1920). Kalau video-only → gabung audio (MergingMediaSource). Yang kena SABR tetap 360p.
    private fun buildSource(s: VideoStreams): MediaSource? {
        val q = s.qualities.firstOrNull() ?: return null
        val video = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(q.videoUrl))
        val audio = s.audioTracks.firstOrNull { it.isOriginal } ?: s.audioTracks.firstOrNull()
        return if (q.needsAudio && audio != null) {
            MergingMediaSource(
                video,
                ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(audio.url))
            )
        } else video
    }

    /**
     * Rekam selera dari short yang DITINGGALKAN, berbobot LAMA NONTON ABSOLUT
     * (bukan ratio bagi durasi yang dulu menghukum video panjang).
     *
     *   nonton ≥1 loop penuh ATAU >15 dtk → suka kuat (+2)
     *   nonton 6–15 dtk                    → minat sedang (+0.5)
     *   skip <5 dtk                        → kurang minat RINGAN (−0.3, bukan blacklist)
     */
    fun recordTasteFor(video: Video, dwellMs: Long) {
        if (prefs.isIncognito()) return
        val dwellSec = dwellMs / 1000f
        val durSec = video.durationSeconds.coerceAtLeast(1).toFloat()
        val loopedFull = dwellSec >= durSec            // short pendek diputar sampai habis (REPEAT_ONE)
        val strength = when {
            loopedFull || dwellSec > 15f -> 2.0f
            dwellSec >= 6f -> 0.5f
            dwellSec < 5f -> -0.3f
            else -> 0.2f
        }
        val words = com.zaaam.Ztube.data.FypFilters.keywordsFromTitle(video.title)
        prefs.recordTaste(video.uploader, words, strength)
    }

    fun pause() { player.playWhenReady = false }
    fun resume() { player.playWhenReady = true }

    /**
     * Rekam tontonan → bahan FYP makin personal. Dipanggil HANYA setelah short
     * ditonton beberapa detik (lihat ShortsScreen), dan DI-SKIP saat Mode Samaran
     * (incognito) — biar sinyal selera bersih & privasi dihormati.
     */
    fun recordWatch(video: Video) {
        if (prefs.isIncognito()) return
        viewModelScope.launch {
            runCatching { repository.recordWatch(video) }
                .onFailure { Log.w("ZtubeShorts", "recordWatch gagal: ${it.message}") }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
