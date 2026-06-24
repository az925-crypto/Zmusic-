package com.zaaam.Ztube.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.QualityOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val loading: Boolean = true,
    val title: String = "",
    val uploader: String = "",
    val currentQuality: String = "",
    val qualities: List<QualityOption> = emptyList(),
    val error: String? = null
)

@OptIn(UnstableApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    application: Application,
    private val repository: VideoRepository,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    val player: ExoPlayer = ExoPlayer.Builder(application).build()

    private val _ui = MutableStateFlow(PlayerUiState())
    val ui: StateFlow<PlayerUiState> = _ui.asStateFlow()

    private val videoId: String = savedStateHandle.get<String>("videoId").orEmpty()
    private val httpFactory = DefaultHttpDataSource.Factory()
    private var audioUrl: String? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.value = PlayerUiState(loading = true)
            try {
                val streams = repository.getStreams(videoId)
                audioUrl = streams.audioUrl
                val default = pickDefault(streams.qualities)
                    ?: throw Exception("Tidak ada stream video tersedia")

                player.setMediaSource(buildSource(default))
                player.prepare()
                player.playWhenReady = true

                _ui.value = PlayerUiState(
                    loading = false,
                    title = streams.title,
                    uploader = streams.uploader,
                    currentQuality = default.label,
                    qualities = streams.qualities
                )
            } catch (e: Exception) {
                _ui.value = PlayerUiState(loading = false, error = e.message ?: "Gagal memuat video")
            }
        }
    }

    /** Ganti kualitas tanpa kehilangan posisi/status main. */
    fun selectQuality(q: QualityOption) {
        if (q.label == _ui.value.currentQuality) return
        val position = player.currentPosition
        val wasPlaying = player.playWhenReady
        player.setMediaSource(buildSource(q))
        player.prepare()
        player.seekTo(position)
        player.playWhenReady = wasPlaying
        _ui.value = _ui.value.copy(currentQuality = q.label)
    }

    // Muxed → langsung. Video-only → gabung dgn audio terpisah (MergingMediaSource).
    private fun buildSource(q: QualityOption): MediaSource {
        val video = ProgressiveMediaSource.Factory(httpFactory)
            .createMediaSource(MediaItem.fromUri(q.videoUrl))
        val a = audioUrl
        return if (q.needsAudio && a != null) {
            val audio = ProgressiveMediaSource.Factory(httpFactory)
                .createMediaSource(MediaItem.fromUri(a))
            MergingMediaSource(video, audio)
        } else {
            video
        }
    }

    // Default: muxed terbaik ≤720p (reliable, ada audio), lalu muxed apa pun, lalu apa pun.
    private fun pickDefault(qualities: List<QualityOption>): QualityOption? =
        qualities.firstOrNull { !it.needsAudio && it.height <= 720 }
            ?: qualities.firstOrNull { !it.needsAudio }
            ?: qualities.firstOrNull()

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
