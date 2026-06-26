package com.zaaam.Ztube.ui.shorts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.Video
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

    init {
        viewModelScope.launch {
            _loading.value = true
            _shorts.value = repository.getShorts()
            _loading.value = false
            if (_shorts.value.isNotEmpty()) playAt(0)
        }
    }

    fun playAt(index: Int) {
        val list = _shorts.value
        if (index !in list.indices || index == currentIndex) return
        currentIndex = index
        viewModelScope.launch {
            try {
                val streams = repository.getStreams(list[index].id)
                val url = streams.qualities.firstOrNull { !it.needsAudio }?.videoUrl
                    ?: streams.qualities.firstOrNull()?.videoUrl ?: return@launch
                player.setMediaItem(MediaItem.fromUri(url))
                player.prepare()
                player.playWhenReady = true
            } catch (_: Exception) { /* lewati short yg gagal */ }
        }
    }

    fun pause() { player.playWhenReady = false }
    fun resume() { player.playWhenReady = true }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
