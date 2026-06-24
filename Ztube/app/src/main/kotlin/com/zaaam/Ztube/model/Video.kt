package com.zaaam.Ztube.model

/** Item video hasil pencarian. */
data class Video(
    val id: String,            // videoId YouTube (11 char)
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long
)

/** Satu opsi kualitas yang bisa dipilih user. */
data class QualityOption(
    val label: String,        // "1080p", "720p", ...
    val height: Int,
    val videoUrl: String,
    val needsAudio: Boolean   // true = stream video-only, harus digabung audio terpisah
)

/** Satu track audio (bahasa) yang bisa dipilih — original atau dubbing. */
data class AudioTrackOption(
    val label: String,        // "English (original)", "Arab", dst
    val url: String,
    val isOriginal: Boolean
)

/** Hasil resolve stream untuk satu video. */
data class VideoStreams(
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val audioTracks: List<AudioTrackOption>,  // kosong kalau tak ada audio terpisah
    val qualities: List<QualityOption>        // urut tinggi → rendah
)
