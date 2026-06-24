package com.zaaam.Ztube.model

/** Item video hasil pencarian. */
data class Video(
    val id: String,            // videoId YouTube (11 char)
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long
)

/** Hasil resolusi stream untuk diputar ExoPlayer. */
data class StreamResult(
    val url: String,
    val title: String,
    val uploader: String,
    val qualityLabel: String
)
