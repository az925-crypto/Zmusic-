package com.zaaam.Ztube.data

import android.app.Application
import android.util.Log
import com.zaaam.Ztube.ZtubeApp
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.model.Video
import com.zaaam.Ztube.model.VideoStreams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoRepository @Inject constructor(
    private val app: Application
) {
    private fun ensureNewPipeReady() {
        (app as? ZtubeApp)?.let { if (!it.isNewPipeReady) it.initNewPipe() }
    }

    private val videoIdRegex = Regex("""(?:v=|youtu\.be/|/v/)([\w-]{11})""")
    private fun extractVideoId(url: String): String? =
        videoIdRegex.find(url)?.groupValues?.get(1)

    private fun StreamInfoItem.toVideo(): Video? {
        val vid = extractVideoId(url) ?: return null
        return Video(
            id = vid,
            title = name ?: return null,
            uploader = uploaderName ?: "Unknown",
            thumbnailUrl = "https://img.youtube.com/vi/$vid/hqdefault.jpg",
            durationSeconds = duration
        )
    }

    // ── Search (VIDEOS, bukan MUSIC_SONGS seperti Zmusic) ──────────────────
    suspend fun search(query: String): List<Video> = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
        val handler = yt.searchQHFactory
            .fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        val info = SearchInfo.getInfo(yt, handler)

        val items = mutableListOf<StreamInfoItem>()
        items.addAll(info.relatedItems.filterIsInstance<StreamInfoItem>())

        var next: Page? = info.nextPage
        var pages = 1
        while (next != null && pages < 2 && items.size < 40) {
            try {
                val more = SearchInfo.getMoreItems(yt, handler, next)
                items.addAll(more.items.filterIsInstance<StreamInfoItem>())
                next = more.nextPage
                pages++
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                break
            }
        }
        items.mapNotNull { it.toVideo() }.distinctBy { it.id }
    }

    // ── Resolve stream + daftar kualitas ───────────────────────────────────
    // Gabungan dua sumber:
    //   1. MUXED (videoStreams) — video+audio jadi satu, langsung putar (tanpa
    //      gabung). Umumnya cuma sampai 360p/720p.
    //   2. VIDEO-ONLY (videoOnlyStreams) — resolusi tinggi (1080p+) tapi tanpa
    //      audio; di player digabung dgn audioUrl pakai MergingMediaSource.
    // Video-only cuma ditawarkan kalau ada audio stream (tanpa audio, video-only
    // = bisu). Tiap tinggi unik diambil sekali; muxed diprioritaskan (lebih simpel).
    suspend fun getStreams(videoId: String): VideoStreams = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        try {
            val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
            val info = StreamInfo.getInfo(yt, "https://www.youtube.com/watch?v=$videoId")

            // Cek isUrl: hanya pakai stream progresif (URL siap putar). Stream
            // DASH/HLS punya content = manifest (bukan URL) → ProgressiveMediaSource
            // akan gagal. (Jebakan §6 referensi NewPipeExtractor.)
            val muxed = info.videoStreams.filter { it.content != null && it.isUrl }
            val videoOnly = info.videoOnlyStreams.filter { it.content != null && it.isUrl }

            // Pilih audio untuk digabung dgn video-only (mode HD). PENTING: utamakan
            // track ORIGINAL — YouTube sering punya banyak track audio (dubbing Arab/
            // Hindi/dll). Tanpa filter ini, audio bitrate-tertinggi bisa jatuh ke
            // track dubbing → video jadi "bahasa Arab". (NewPipe v0.26.3 deteksi tipe
            // track via xTags, #1504.) audioTrackType null = anggap original.
            val audioCandidates = info.audioStreams.filter { it.content != null && it.isUrl }
            val bestAudio = audioCandidates
                .filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }
                .maxByOrNull { it.averageBitrate }
                ?: audioCandidates.maxByOrNull { it.averageBitrate }
            val audioUrl = bestAudio?.content

            Log.d(
                "ZtubeService",
                "getStreams $videoId — muxed=${muxed.size}, videoOnly=${videoOnly.size}, " +
                    "audio=${info.audioStreams.size}, pickedTrack=${bestAudio?.audioTrackType}, " +
                    "locale=${bestAudio?.audioLocale}, hasAudioUrl=${audioUrl != null}"
            )
            info.errors.forEachIndexed { i, err ->
                Log.w("ZtubeService", "getStreams $videoId — extractorError[$i]: ${err.javaClass.simpleName}: ${err.message}")
            }

            // Map height -> opsi; muxed dimasukkan dulu (prioritas, tak perlu gabung).
            val byHeight = linkedMapOf<Int, QualityOption>()
            for (s in muxed) {
                val h = s.height
                if (h > 0 && !byHeight.containsKey(h)) {
                    byHeight[h] = QualityOption(s.resolution ?: "${h}p", h, s.content!!, needsAudio = false)
                }
            }
            if (audioUrl != null) {
                for (s in videoOnly) {
                    val h = s.height
                    if (h > 0 && !byHeight.containsKey(h)) {
                        byHeight[h] = QualityOption(s.resolution ?: "${h}p", h, s.content!!, needsAudio = true)
                    }
                }
            }

            val qualities = byHeight.values.sortedByDescending { it.height }
            if (qualities.isEmpty()) throw Exception("Tidak ada stream video tersedia untuk video ini")

            VideoStreams(
                title = info.name ?: "Video",
                uploader = info.uploaderName ?: "Unknown",
                audioUrl = audioUrl,
                qualities = qualities
            )
        } catch (e: Exception) {
            Log.e("ZtubeService", "getStreams GAGAL untuk videoId=$videoId", e)
            throw e
        }
    }
}
