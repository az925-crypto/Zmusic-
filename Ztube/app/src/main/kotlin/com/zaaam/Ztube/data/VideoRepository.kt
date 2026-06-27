package com.zaaam.Ztube.data

import android.app.Application
import android.util.Log
import com.zaaam.Ztube.ZtubeApp
import com.zaaam.Ztube.model.AudioTrackOption
import com.zaaam.Ztube.model.Channel
import com.zaaam.Ztube.model.Comment
import com.zaaam.Ztube.model.QualityOption
import com.zaaam.Ztube.model.Video
import com.zaaam.Ztube.model.VideoStreams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoRepository @Inject constructor(
    private val app: Application,
    private val dao: com.zaaam.Ztube.data.local.LibraryDao
) {
    private fun ensureNewPipeReady() {
        (app as? ZtubeApp)?.let { if (!it.isNewPipeReady) it.initNewPipe() }
    }

    private val videoIdRegex = Regex("""(?:v=|youtu\.be/|/v/)([\w-]{11})""")
    private fun extractVideoId(url: String): String? =
        videoIdRegex.find(url)?.groupValues?.get(1)

    private fun StreamInfoItem.toVideo(): Video? {
        val vid = extractVideoId(url) ?: return null
        val avatar = try { uploaderAvatars.firstOrNull()?.url } catch (_: Exception) { null }
        return Video(
            id = vid,
            title = name ?: return null,
            uploader = uploaderName ?: "Unknown",
            thumbnailUrl = "https://img.youtube.com/vi/$vid/hqdefault.jpg",
            durationSeconds = duration,
            uploaderAvatarUrl = avatar?.takeIf { it.isNotBlank() },
            viewCount = viewCount,
            uploadedText = textualUploadDate,
            uploaderUrl = uploaderUrl?.takeIf { it.isNotBlank() }
        )
    }

    // ── Feed Trending (biar Home nggak kosong, ala YouTube) ────────────────
    suspend fun getTrending(): List<Video> = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        try {
            val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
            val kioskList = yt.kioskList
            val kioskId = if ("Trending" in kioskList.availableKiosks) "Trending" else kioskList.defaultKioskId
            val extractor = kioskList.getExtractorById(kioskId, null)
            extractor.fetchPage()
            val items = extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toVideo() }
                .distinctBy { it.id }
                .shuffled() // variasi: urutan beda tiap load (bukan "itu itu aja")
            if (items.isNotEmpty()) return@withContext items
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ZtubeService", "getTrending gagal — fallback ke search", e)
        }
        // Fallback: search video populer biar Home tetap berisi.
        try { search("trending hari ini") } catch (_: Exception) { emptyList() }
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

            // Kumpulkan track audio per bahasa. YouTube sering punya banyak track
            // (original + dubbing Arab/Hindi/dll — NewPipe v0.26.3 deteksi via xTags
            // #1504). Group per track, ambil bitrate tertinggi tiap track, urutkan
            // original di depan. Track ORIGINAL = default (lihat PlayerViewModel) biar
            // HD nggak ketuker ke dubbing.
            val audioCandidates = info.audioStreams.filter { it.content != null && it.isUrl }
            val audioTracks = audioCandidates
                .groupBy { it.audioTrackId ?: it.audioLocale?.toString() ?: "default" }
                .mapNotNull { (_, streams) -> streams.maxByOrNull { it.averageBitrate } }
                .map { s ->
                    val isOrig = s.audioTrackType == null || s.audioTrackType == AudioTrackType.ORIGINAL
                    AudioTrackOption(label = audioLabel(s, isOrig), url = s.content!!, isOriginal = isOrig)
                }
                .sortedByDescending { it.isOriginal }

            Log.d(
                "ZtubeService",
                "getStreams $videoId — muxed=${muxed.size}, videoOnly=${videoOnly.size}, " +
                    "audioTracks=${audioTracks.size} ${audioTracks.map { it.label }}"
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
            // Video-only (HD) hanya kalau ada audio terpisah untuk digabung.
            if (audioTracks.isNotEmpty()) {
                for (s in videoOnly) {
                    val h = s.height
                    if (h > 0 && !byHeight.containsKey(h)) {
                        byHeight[h] = QualityOption(s.resolution ?: "${h}p", h, s.content!!, needsAudio = true)
                    }
                }
            }

            val qualities = byHeight.values.sortedByDescending { it.height }
            if (qualities.isEmpty()) throw Exception("Tidak ada stream video tersedia untuk video ini")

            val avatar = try { info.uploaderAvatars.firstOrNull()?.url } catch (_: Exception) { null }
            val related = try {
                info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideo() }.distinctBy { it.id }.take(15)
            } catch (_: Exception) { emptyList() }

            VideoStreams(
                title = info.name ?: "Video",
                uploader = info.uploaderName ?: "Unknown",
                durationSeconds = info.duration,
                audioTracks = audioTracks,
                qualities = qualities,
                viewCount = info.viewCount,
                uploadedText = info.textualUploadDate,
                uploaderAvatarUrl = avatar?.takeIf { it.isNotBlank() },
                subscriberCount = info.uploaderSubscriberCount,
                uploaderUrl = info.uploaderUrl?.takeIf { it.isNotBlank() },
                related = related
            )
        } catch (e: Exception) {
            Log.e("ZtubeService", "getStreams GAGAL untuk videoId=$videoId", e)
            throw e
        }
    }

    private fun audioLabel(s: AudioStream, isOriginal: Boolean): String {
        val name = s.audioTrackName
            ?: s.audioLocale?.displayLanguage?.takeIf { it.isNotBlank() }
            ?: if (isOriginal) "Asli" else "Audio"
        return if (isOriginal && !name.contains("orig", ignoreCase = true)) "$name (asli)" else name
    }

    // ── Channel (halaman channel + langganan) ──────────────────────────────
    suspend fun getChannel(channelUrl: String): Channel = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
        val info = ChannelInfo.getInfo(yt, channelUrl)
        val avatar = try { info.avatars.firstOrNull()?.url } catch (_: Exception) { null }
        val videos = mutableListOf<Video>()
        try {
            // Ambil tab "Videos" (NewPipe 0.26 pisah channel jadi beberapa tab).
            val tab = info.tabs.firstOrNull { it.contentFilters.contains(ChannelTabs.VIDEOS) }
                ?: info.tabs.firstOrNull()
            if (tab != null) {
                val tabInfo = ChannelTabInfo.getInfo(yt, tab)
                videos += tabInfo.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideo() }
            }
        } catch (e: Exception) {
            Log.w("ZtubeService", "getChannel tab gagal", e)
        }
        Channel(
            url = channelUrl,
            name = info.name ?: "Channel",
            avatarUrl = avatar?.takeIf { it.isNotBlank() },
            subscriberCount = info.subscriberCount,
            videos = videos.distinctBy { it.id }
        )
    }

    /** Video terbaru dari satu channel (buat feed Langganan). */
    suspend fun getChannelVideos(channelUrl: String, limit: Int = 10): List<Video> =
        try { getChannel(channelUrl).videos.take(limit) } catch (_: Exception) { emptyList() }

    // ── Komentar (BACA saja) ───────────────────────────────────────────────
    suspend fun getComments(videoId: String): List<Comment> = withContext(Dispatchers.IO) {
        ensureNewPipeReady()
        try {
            val yt = NewPipe.getService(ServiceList.YouTube.serviceId)
            val info = CommentsInfo.getInfo(yt, "https://www.youtube.com/watch?v=$videoId")
            info.relatedItems.take(50).map { c ->
                val av = try { c.uploaderAvatars.firstOrNull()?.url } catch (_: Exception) { null }
                Comment(
                    author = c.uploaderName ?: "",
                    authorAvatarUrl = av?.takeIf { it.isNotBlank() },
                    text = c.commentText?.content ?: "",
                    likeCount = c.likeCount,
                    time = c.textualUploadDate
                )
            }
        } catch (e: Exception) {
            Log.w("ZtubeService", "getComments gagal untuk $videoId", e)
            emptyList()
        }
    }

    // Pool query Shorts — dirotasi acak biar feed nggak "itu itu aja".
    private val shortsQueries = listOf(
        "shorts viral", "shorts lucu", "shorts gaming", "shorts musik",
        "shorts olahraga", "shorts masak", "shorts otomotif", "shorts sepakbola", "shorts tutorial"
    )

    // ── Shorts / FYP (feed video pendek, personalized) ─────────────────────
    //
    // FYP versi sendiri — karena algoritma & histori akun YouTube tak bisa
    // diakses tanpa login OAuth. Bahan dirakit dari sinyal LOKAL:
    //   • channel yang sering & lama kamu tonton  (dao.topUploaders)
    //   • channel langganan
    //   • related dari beberapa video terakhir (bukan cuma 1 → variasi)
    //   • trending sebagai bumbu penemuan
    // Lalu buang video yang sudah ditonton (anti "itu-itu aja") + shuffle.

    /** Daftar videoId yang sudah pernah muncul di sesi ini (anti-ulang dalam sesi). */
    private val seenThisSession = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun resetFypSession() = seenThisSession.clear()

    /** Rekam tontonan ke history (bahan personalisasi FYP). */
    suspend fun recordWatch(video: Video) = withContext(Dispatchers.IO) {
        val count = (dao.getPlayCount(video.id) ?: 0) + 1
        dao.upsertHistory(
            com.zaaam.Ztube.data.local.WatchHistoryEntity(
                videoId = video.id,
                title = video.title,
                uploader = video.uploader,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                watchedAt = System.currentTimeMillis(),
                playCount = count
            )
        )
    }

    suspend fun getShorts(): List<Video> = getFyp()

    suspend fun getFyp(): List<Video> = withContext(Dispatchers.IO) {
        // 1) Bangun query dari SELERA, fallback ke query generik kalau belum ada histori
        val topUploaders = runCatching { dao.topUploaders(5) }.getOrDefault(emptyList())
        val subs = runCatching { dao.subscriptionsOnce().map { it.name } }.getOrDefault(emptyList())

        val interestQueries = (topUploaders + subs)
            .filter { it.isNotBlank() && it != "Unknown" }
            .distinct()
            .map { "$it shorts" }

        // Campuran query: 70% dari minat, sisanya generik biar tetap ada penemuan
        val queries = buildList {
            addAll(interestQueries.shuffled().take(3))
            addAll(shortsQueries.shuffled().take(2))
        }.ifEmpty { shortsQueries.shuffled().take(3) }

        // 2) Tarik hasil dari beberapa query paralel-ish (sequential aman buat HP)
        val pool = mutableListOf<Video>()
        for (q in queries) {
            val r = runCatching { search(q) }.getOrDefault(emptyList())
            pool += r.filter { it.durationSeconds in 1..75 }
        }

        // 3) Anti-ulang: buang yang sudah pernah ditonton + sudah muncul sesi ini
        val watchedIds = runCatching { dao.allWatchedIds().toSet() }.getOrDefault(emptySet())

        val fresh = pool
            .distinctBy { it.id }
            .filter { it.id !in watchedIds && it.id !in seenThisSession }

        // 4) Kalau habis (semua sudah ditonton), longgarkan: boleh tampilkan yang sudah ditonton
        val result = (if (fresh.size >= 8) fresh else pool.distinctBy { it.id }.filter { it.id !in seenThisSession })
            .shuffled()
            .take(30)

        result.forEach { seenThisSession.add(it.id) }
        result
    }

    /** Halaman berikutnya untuk infinite scroll — query baru tiap dipanggil. */
    suspend fun getMoreFyp(): List<Video> = getFyp()
}
