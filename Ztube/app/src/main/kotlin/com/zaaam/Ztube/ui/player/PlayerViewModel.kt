package com.zaaam.Ztube.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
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
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.NowPlaying
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.data.local.PlaylistEntity
import com.zaaam.Ztube.model.AudioTrackOption
import com.zaaam.Ztube.model.Comment
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val loading: Boolean = true,
    val videoId: String = "",
    val title: String = "",
    val uploader: String = "",
    val uploaderAvatarUrl: String? = null,
    val uploaderUrl: String? = null,
    val viewCount: Long = -1,
    val uploadedText: String? = null,
    val subscriberCount: Long = -1,
    val related: List<Video> = emptyList(),
    val currentQuality: String = "",
    val qualities: List<QualityOption> = emptyList(),
    val currentAudio: String = "",
    val audioTracks: List<AudioTrackOption> = emptyList(),
    val isSaved: Boolean = false,
    val isLiked: Boolean = false,
    val isSubscribed: Boolean = false,
    val autoplay: Boolean = true,
    val comments: List<Comment> = emptyList(),
    val commentsLoading: Boolean = false,
    val playlists: List<PlaylistEntity> = emptyList(),
    val error: String? = null
)

@OptIn(UnstableApi::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    application: Application,
    private val repository: VideoRepository,
    private val library: LibraryRepository,
    private val nowPlaying: NowPlaying,
    private val appPrefs: AppPrefs,
    val player: ExoPlayer,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val _ui = MutableStateFlow(PlayerUiState())
    val ui: StateFlow<PlayerUiState> = _ui.asStateFlow()

    private val _autoPlayNext = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val autoPlayNext: SharedFlow<String> = _autoPlayNext.asSharedFlow()

    private val videoId: String = savedStateHandle.get<String>("videoId").orEmpty()
    private val httpFactory = DefaultHttpDataSource.Factory()

    private var qualities = emptyList<QualityOption>()
    private var audioTracks = emptyList<AudioTrackOption>()
    private var currentQuality: QualityOption? = null
    private var selectedAudio: AudioTrackOption? = null
    private var currentVideo: Video? = null
    private var channelUrl: String? = null
    private var channelName: String = ""
    private var channelAvatar: String? = null
    private var nextVideoId: String? = null
    private var commentsLoadedFor: String? = null   // komentar di-load lazy, sekali per video

    private val channelFlow = MutableStateFlow<String?>(null)

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED && appPrefs.isAutoplay()) {
                nextVideoId?.let { _autoPlayNext.tryEmit(it) }
            }
        }
    }

    init {
        player.addListener(listener)
        load()
        viewModelScope.launch { library.isSaved(videoId).collect { _ui.value = _ui.value.copy(isSaved = it) } }
        viewModelScope.launch { library.isLiked(videoId).collect { _ui.value = _ui.value.copy(isLiked = it) } }
        viewModelScope.launch { library.playlists().collect { _ui.value = _ui.value.copy(playlists = it) } }
        viewModelScope.launch { appPrefs.autoplay.collect { _ui.value = _ui.value.copy(autoplay = it) } }
        viewModelScope.launch {
            channelFlow.flatMapLatest { url -> if (url == null) flowOf(false) else library.isSubscribed(url) }
                .collect { _ui.value = _ui.value.copy(isSubscribed = it) }
        }
    }

    fun load() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            try {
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
                channelUrl = streams.uploaderUrl
                channelName = streams.uploader
                channelAvatar = streams.uploaderAvatarUrl
                channelFlow.value = streams.uploaderUrl
                nextVideoId = streams.related.firstOrNull()?.id

                if (sameVideo) {
                    currentQuality = qualities.firstOrNull { it.label == nowPlaying.qualityLabel } ?: default
                    selectedAudio = audioTracks.firstOrNull { it.label == nowPlaying.audioLabel }
                        ?: audioTracks.firstOrNull { it.isOriginal } ?: audioTracks.firstOrNull()
                } else {
                    selectedAudio = audioTracks.firstOrNull { it.isOriginal } ?: audioTracks.firstOrNull()
                    currentQuality = default
                    switchTo(default, keepPosition = false)   // VIDEO BARU → mulai dari 0 (bukan posisi video lama)
                    player.playWhenReady = true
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
                    uploaderUrl = streams.uploaderUrl,
                    viewCount = streams.viewCount,
                    uploadedText = streams.uploadedText,
                    subscriberCount = streams.subscriberCount,
                    related = streams.related,
                    currentQuality = currentQuality?.label.orEmpty(),
                    qualities = qualities,
                    currentAudio = selectedAudio?.label.orEmpty(),
                    audioTracks = audioTracks
                )
                // Komentar TIDAK auto-load — di-load lazy saat user buka (default tertutup, ala YouTube).
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(loading = false, error = e.message ?: "Gagal memuat video")
            }
        }
    }

    /** Dipanggil dari UI saat user MEMBUKA kolom komentar. Load sekali per video. */
    fun loadComments() {
        if (commentsLoadedFor == videoId) return
        commentsLoadedFor = videoId
        viewModelScope.launch {
            _ui.value = _ui.value.copy(commentsLoading = true)
            val c = repository.getComments(videoId)
            _ui.value = _ui.value.copy(comments = c, commentsLoading = false)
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
        val target = currentQuality?.takeIf { it.needsAudio } ?: qualities.firstOrNull { it.needsAudio } ?: currentQuality
        if (target != null) { currentQuality = target; switchTo(target) }
        nowPlaying.audioLabel = track.label
        nowPlaying.qualityLabel = currentQuality?.label.orEmpty()
        _ui.value = _ui.value.copy(currentAudio = track.label, currentQuality = currentQuality?.label ?: _ui.value.currentQuality)
    }

    fun toggleSave() {
        val video = currentVideo ?: return
        viewModelScope.launch { if (_ui.value.isSaved) library.unsave(video.id) else library.save(video) }
    }

    fun toggleLike() {
        val video = currentVideo ?: return
        viewModelScope.launch { if (_ui.value.isLiked) library.unlike(video.id) else library.like(video) }
    }

    fun toggleSubscribe() {
        val url = channelUrl ?: return
        viewModelScope.launch {
            if (_ui.value.isSubscribed) library.unsubscribe(url)
            else library.subscribe(url, channelName, channelAvatar)
        }
    }

    /** Maju/mundur (double-tap seek). deltaMs negatif = mundur. Dijaga di rentang valid. */
    fun seekBy(deltaMs: Long) {
        val dur = player.duration
        val max = if (dur > 0) dur else Long.MAX_VALUE
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, max))
    }

    fun setAutoplay(on: Boolean) = appPrefs.setAutoplay(on)

    fun addToPlaylist(playlistId: Long) {
        val video = currentVideo ?: return
        viewModelScope.launch { library.addToPlaylist(playlistId, video) }
    }

    fun createPlaylistAndAdd(name: String) {
        val video = currentVideo ?: return
        viewModelScope.launch { val id = library.createPlaylist(name); library.addToPlaylist(id, video) }
    }

    // keepPosition=true → pertahankan posisi (ganti kualitas/audio). false → mulai 0 (video baru).
    private fun switchTo(q: QualityOption, keepPosition: Boolean = true) {
        val position = player.currentPosition
        val wasPlaying = player.playWhenReady
        player.setMediaSource(buildSource(q))
        player.prepare()
        if (keepPosition) player.seekTo(position)
        player.playWhenReady = wasPlaying
    }

    private fun buildSource(q: QualityOption): MediaSource {
        val video = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(q.videoUrl))
        val audio = selectedAudio
        return if (q.needsAudio && audio != null) {
            val audioSource = ProgressiveMediaSource.Factory(httpFactory).createMediaSource(MediaItem.fromUri(audio.url))
            MergingMediaSource(video, audioSource)
        } else video
    }

    private fun pickDefault(qualities: List<QualityOption>): QualityOption? =
        qualities.firstOrNull { !it.needsAudio && it.height <= 720 }
            ?: qualities.firstOrNull { !it.needsAudio }
            ?: qualities.firstOrNull()

    override fun onCleared() {
        // Listener dilepas (player singleton TIDAK di-release — dipakai background).
        player.removeListener(listener)
        super.onCleared()
    }
}
