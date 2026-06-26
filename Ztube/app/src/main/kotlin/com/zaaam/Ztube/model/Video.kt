package com.zaaam.Ztube.model

/** Item video (hasil pencarian / feed / pustaka). */
data class Video(
    val id: String,            // videoId YouTube (11 char)
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val uploaderAvatarUrl: String? = null,   // avatar channel (feed ala YouTube)
    val viewCount: Long = -1,                // -1 = tak diketahui
    val uploadedText: String? = null,        // "3 hari lalu" dsb
    val uploaderUrl: String? = null          // URL channel (buat langganan/halaman channel)
)

/** Info channel + daftar videonya (halaman Channel). */
data class Channel(
    val url: String,
    val name: String,
    val avatarUrl: String?,
    val subscriberCount: Long,
    val videos: List<Video>
)

/** Satu komentar (baca saja). */
data class Comment(
    val author: String,
    val authorAvatarUrl: String?,
    val text: String,
    val likeCount: Int,
    val time: String?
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
    val qualities: List<QualityOption>,       // urut tinggi → rendah
    val viewCount: Long = -1,
    val uploadedText: String? = null,
    val uploaderAvatarUrl: String? = null,
    val subscriberCount: Long = -1,
    val uploaderUrl: String? = null,
    val related: List<Video> = emptyList()    // "Selanjutnya"
)
