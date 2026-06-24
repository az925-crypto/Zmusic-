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

/** Hasil resolve stream untuk satu video, termasuk daftar kualitas. */
data class VideoStreams(
    val title: String,
    val uploader: String,
    val audioUrl: String?,              // audio terbaik, untuk digabung dgn video-only
    val qualities: List<QualityOption>  // urut tinggi → rendah
)
