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
    private val repository: VideoRepository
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

    private val httpFactory = DefaultHttpDataSource.Factory()

    init {
        viewModelScope.launch {
            _loading.value = true
            repository.resetFypSession()          // mulai sesi FYP baru tiap buka
            _shorts.value = repository.getShorts()
            _loading.value = false
            if (_shorts.value.isNotEmpty()) playAt(0)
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
                val streams = repository.getStreams(list[index].id)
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
    }

    // Kualitas HD: video-only tertinggi (≤1080p) + audio digabung (MergingMediaSource),
    // bukan muxed 360p yang burik. Pola sama dengan PlayerViewModel.buildSource.
    private fun buildSource(s: VideoStreams): MediaSource? {
        val q = s.qualities.firstOrNull { it.height in 1..1080 } ?: s.qualities.firstOrNull() ?: return null
        val video = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(q.videoUrl))
        val audio = s.audioTracks.firstOrNull { it.isOriginal } ?: s.audioTracks.firstOrNull()
        return if (q.needsAudio && audio != null) {
            MergingMediaSource(
                video,
                ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(audio.url))
            )
        } else video
    }

    fun pause() { player.playWhenReady = false }
    fun resume() { player.playWhenReady = true }

    /** Rekam video yang ditonton ke history → jadi bahan FYP makin personal. */
    fun recordWatch(video: Video) {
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
