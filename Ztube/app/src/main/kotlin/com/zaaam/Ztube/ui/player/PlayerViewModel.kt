package com.zaaam.Ztube.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.zaaam.Ztube.data.VideoRepository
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
    val quality: String = "",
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

    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.value = PlayerUiState(loading = true)
            try {
                val stream = repository.getStream(videoId)
                player.setMediaItem(MediaItem.fromUri(stream.url))
                player.prepare()
                player.playWhenReady = true
                _ui.value = PlayerUiState(
                    loading = false,
                    title = stream.title,
                    uploader = stream.uploader,
                    quality = stream.qualityLabel
                )
            } catch (e: Exception) {
                _ui.value = PlayerUiState(loading = false, error = e.message ?: "Gagal memuat video")
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
