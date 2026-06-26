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
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.NowPlaying
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.data.local.PlaylistEntity
import com.zaaam.Ztube.model.AudioTrackOption
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val loading: Boolean = true,
    val videoId: String = "",
    val title: String = "",
    val uploader: String = "",
    val uploaderAvatarUrl: String? = null,
    val viewCount: Long = -1,
    val uploadedText: String? = null,
    val subscriberCount: Long = -1,
    val related: List<com.zaaam.Ztube.model.Video> = emptyList(),
    val currentQuality: String = "",
    val qualities: List<QualityOption> = emptyList(),
    val currentAudio: String = "",
    val audioTracks: List<AudioTrackOption> = emptyList(),
    val isSaved: Boolean = false,
    val playlists: List<PlaylistEntity> = emptyList(),
    val error: String? = null
)

@OptIn(UnstableApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    application: Application,
    private val repository: VideoRepository,
    private val library: LibraryRepository,
    private val nowPlaying: NowPlaying,
    private val appPrefs: com.zaaam.Ztube.data.AppPrefs,
    val player: ExoPlayer,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(PlayerUiState())
    val ui: StateFlow<PlayerUiState> = _ui.asStateFlow()

    private val videoId: String = savedStateHandle.get<String>("videoId").orEmpty()
    private val httpFactory = DefaultHttpDataSource.Factory()

    private var qualities = emptyList<QualityOption>()
    private var audioTracks = emptyList<AudioTrackOption>()
    private var currentQuality: QualityOption? = null
    private var selectedAudio: AudioTrackOption? = null
    private var currentVideo: Video? = null

    init {
        load()
        // Status bookmark & daftar playlist reaktif.
        viewModelScope.launch {
            library.isSaved(videoId).collect { saved ->
                _ui.value = _ui.value.copy(isSaved = saved)
            }
        }
        viewModelScope.launch {
            library.playlists().collect { pls ->
                _ui.value = _ui.value.copy(playlists = pls)
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            try {
                // Buka ulang video yg sama (mis. dari mini-player)? Jangan reset player.
                val sameVideo = nowPlaying.loadedVideoId == videoId && player.currentMediaItem != null
                val streams = repository.getStreams(videoId)
                qualities = streams.qualities
                audioTracks = streams.audioTracks
                val default = pickDefault(qualities) ?: throw Exception("Tidak ada stream video tersedia")
                currentVideo = Video(
                    id = videoId,
                    title = streams.title,
                    uploader = streams.uploader,
                    thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg",
                    durationSeconds = streams.durationSeconds
                )

                if (sameVideo) {
                    // Pertahankan posisi & status main; restore pilihan terakhir.
                    currentQuality = qualities.firstOrNull { it.label == nowPlaying.qualityLabel } ?: default
                    selectedAudio = audioTracks.firstOrNull { it.label == nowPlaying.audioLabel }
                        ?: audioTracks.firstOrNull { it.isOriginal } ?: audioTracks.firstOrNull()
                } else {
                    selectedAudio = audioTracks.firstOrNull { it.isOriginal } ?: audioTracks.firstOrNull()
                    currentQuality = default
                    switchTo(default)
                    player.playWhenReady = true
                    // Mode Samaran: jangan rekam riwayat.
                    if (!appPrefs.isIncognito()) currentVideo?.let { library.recordWatch(it) }
                }

                currentVideo?.let { nowPlaying.set(it) }
                nowPlaying.qualityLabel = currentQuality?.label.orEmpty()
                nowPlaying.audioLabel = selectedAudio?.label.orEmpty()

                _ui.value = _ui.value.copy(
                    loading = false,
                    videoId = videoId,
                    title = streams.title,
                    uploader = streams.uploader,
                    uploaderAvatarUrl = streams.uploaderAvatarUrl,
                    viewCount = streams.viewCount,
                    uploadedText = streams.uploadedText,
                    subscriberCount = streams.subscriberCount,
                    related = streams.related,
                    currentQuality = currentQuality?.label.orEmpty(),
                    qualities = qualities,
                    currentAudio = selectedAudio?.label.orEmpty(),
                    audioTracks = audioTracks
                )
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(loading = false, error = e.message ?: "Gagal memuat video")
            }
        }
    }

    fun selectQuality(q: QualityOption) {
        if (q.label == currentQuality?.label) return
        currentQuality = q
        switchTo(q)
        nowPlaying.qualityLabel = q.label
        _ui.value = _ui.value.copy(currentQuality = q.label)
    }

    fun selectAudio(track: AudioTrackOption) {
        selectedAudio = track
        val target = currentQuality?.takeIf { it.needsAudio }
            ?: qualities.firstOrNull { it.needsAudio }
            ?: currentQuality
        if (target != null) {
            currentQuality = target
            switchTo(target)
        }
        nowPlaying.audioLabel = track.label
        nowPlaying.qualityLabel = currentQuality?.label.orEmpty()
        _ui.value = _ui.value.copy(
            currentAudio = track.label,
            currentQuality = currentQuality?.label ?: _ui.value.currentQuality
        )
    }

    fun toggleSave() {
        val video = currentVideo ?: return
        viewModelScope.launch {
            if (_ui.value.isSaved) library.unsave(video.id) else library.save(video)
        }
    }

    fun addToPlaylist(playlistId: Long) {
        val video = currentVideo ?: return
        viewModelScope.launch { library.addToPlaylist(playlistId, video) }
    }

    fun createPlaylistAndAdd(name: String) {
        val video = currentVideo ?: return
        viewModelScope.launch {
            val id = library.createPlaylist(name)
            library.addToPlaylist(id, video)
        }
    }

    private fun switchTo(q: QualityOption) {
        val position = player.currentPosition
        val wasPlaying = player.playWhenReady
        player.setMediaSource(buildSource(q))
        player.prepare()
        player.seekTo(position)
        player.playWhenReady = wasPlaying
    }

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

    private fun pickDefault(qualities: List<QualityOption>): QualityOption? =
        qualities.firstOrNull { !it.needsAudio && it.height <= 720 }
            ?: qualities.firstOrNull { !it.needsAudio }
            ?: qualities.firstOrNull()

    // CATATAN: player TIDAK di-release di sini — singleton, dipakai bersama
    // PlaybackService biar audio lanjut di background. Berhenti via notifikasi
    // media atau saat app di-swipe dari recent (lihat PlaybackService).
}
