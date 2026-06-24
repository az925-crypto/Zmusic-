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
import com.zaaam.Ztube.model.AudioTrackOption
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
    val currentAudio: String = "",
    val audioTracks: List<AudioTrackOption> = emptyList(),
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

    private var qualities = emptyList<QualityOption>()
    private var audioTracks = emptyList<AudioTrackOption>()
    private var currentQuality: QualityOption? = null
    private var selectedAudio: AudioTrackOption? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.value = PlayerUiState(loading = true)
            try {
                val streams = repository.getStreams(videoId)
                qualities = streams.qualities
                audioTracks = streams.audioTracks
                selectedAudio = audioTracks.firstOrNull { it.isOriginal } ?: audioTracks.firstOrNull()
                val default = pickDefault(qualities) ?: throw Exception("Tidak ada stream video tersedia")
                currentQuality = default

                switchTo(default)
                player.playWhenReady = true

                _ui.value = PlayerUiState(
                    loading = false,
                    title = streams.title,
                    uploader = streams.uploader,
                    currentQuality = default.label,
                    qualities = qualities,
                    currentAudio = selectedAudio?.label.orEmpty(),
                    audioTracks = audioTracks
                )
            } catch (e: Exception) {
                _ui.value = PlayerUiState(loading = false, error = e.message ?: "Gagal memuat video")
            }
        }
    }

    fun selectQuality(q: QualityOption) {
        if (q.label == currentQuality?.label) return
        currentQuality = q
        switchTo(q)
        _ui.value = _ui.value.copy(currentQuality = q.label)
    }

    fun selectAudio(track: AudioTrackOption) {
        selectedAudio = track
        // Audio terpisah hanya kepakai di stream video-only (HD). Kalau lagi di
        // muxed (audio embedded), pindah ke video-only terbaik biar bahasa pilihan
        // beneran kedengeran.
        val target = currentQuality?.takeIf { it.needsAudio }
            ?: qualities.firstOrNull { it.needsAudio }
            ?: currentQuality
        if (target != null) {
            currentQuality = target
            switchTo(target)
        }
        _ui.value = _ui.value.copy(
            currentAudio = track.label,
            currentQuality = currentQuality?.label ?: _ui.value.currentQuality
        )
    }

    // Set media source untuk quality, pertahankan posisi & status main.
    private fun switchTo(q: QualityOption) {
        val position = player.currentPosition
        val wasPlaying = player.playWhenReady
        player.setMediaSource(buildSource(q))
        player.prepare()
        player.seekTo(position)
        player.playWhenReady = wasPlaying
    }

    // Muxed → langsung. Video-only → gabung dgn audio terpilih (MergingMediaSource).
    private fun buildSource(q: QualityOption): MediaSource {
        val video = ProgressiveMediaSource.Factory(httpFactory)
            .createMediaSource(MediaItem.fromUri(q.videoUrl))
        val audio = selectedAudio
        return if (q.needsAudio && audio != null) {
            val audioSource = ProgressiveMediaSource.Factory(httpFactory)
                .createMediaSource(MediaItem.fromUri(audio.url))
            MergingMediaSource(video, audioSource)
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
