package com.zaaam.Ztube.data

import com.zaaam.Ztube.model.Video
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * State "yang lagi diputar" app-wide. Dipakai mini-player (dock di bawah saat
 * keluar dari layar Player) supaya tahu video aktif tanpa reload. Player-nya
 * sendiri = ExoPlayer singleton; ini cuma metadata + penanda.
 */
@Singleton
class NowPlaying @Inject constructor() {

    private val _current = MutableStateFlow<Video?>(null)
    val current: StateFlow<Video?> = _current.asStateFlow()

    /** videoId yang sudah di-set ke player (biar buka ulang tak reset posisi). */
    var loadedVideoId: String? = null
        private set

    // Label kualitas/audio terakhir — buat restore tampilan saat buka ulang.
    var qualityLabel: String = ""
    var audioLabel: String = ""

    fun set(video: Video) {
        _current.value = video
        loadedVideoId = video.id
    }

    fun clear() {
        _current.value = null
        loadedVideoId = null
    }
}
