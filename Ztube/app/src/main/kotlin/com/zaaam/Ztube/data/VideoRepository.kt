package com.zaaam.Ztube.data

import android.app.Application
import android.util.Log
import com.zaaam.Ztube.ZtubeApp
import com.zaaam.Ztube.model.StreamResult
import com.zaaam.Ztube.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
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

    // ── Resolve stream URL untuk diputar ───────────────────────────────────
    // Pakai MUXED stream (video+audio jadi satu) — paling reliable untuk
    // progressive playback ExoPlayer.
    //
    // TODO kualitas tinggi (720p/1080p): YouTube memisah video-only & audio-only
    //      (DASH). Untuk itu pakai info.dashMpdUrl + media3-exoplayer-dash, atau
    //      gabungkan videoOnlyStreams + audioStreams via MergingMediaSource.
    suspend fun getStream(videoId: String): StreamResult = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        try {
            val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
            val info = StreamInfo.getInfo(yt, "https://www.youtube.com/watch?v=$videoId")

            val muxed = info.videoStreams.filter { it.content != null }
            Log.d(
                "ZtubeService",
                "getStream $videoId — muxed=${muxed.size}, videoOnly=${info.videoOnlyStreams.size}, " +
                    "audio=${info.audioStreams.size}, dash=${!info.dashMpdUrl.isNullOrEmpty()}"
            )
            info.errors.forEachIndexed { i, err ->
                Log.w("ZtubeService", "getStream $videoId — extractorError[$i]: ${err.javaClass.simpleName}: ${err.message}")
            }

            // Pilih muxed tertinggi sampai 720p (hemat kuota), fallback ke yang ada.
            val best = muxed.filter { it.height in 1..720 }.maxByOrNull { it.height }
                ?: muxed.maxByOrNull { it.height }
                ?: muxed.firstOrNull()
                ?: throw Exception("Tidak ada stream video tersedia untuk video ini")

            StreamResult(
                url = best.content!!,
                title = info.name ?: "Video",
                uploader = info.uploaderName ?: "Unknown",
                qualityLabel = best.resolution ?: "${best.height}p"
            )
        } catch (e: Exception) {
            Log.e("ZtubeService", "getStream GAGAL untuk videoId=$videoId", e)
            throw e
        }
    }
}
