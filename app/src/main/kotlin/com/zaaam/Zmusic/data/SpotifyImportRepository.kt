package com.zaaam.Zmusic.data

import android.util.Log
import com.zaaam.Zmusic.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

data class SpotifyTrack(
    val title: String,
    val artists: List<String>,
    val durationMs: Long
)

data class SpotifyImportMetadata(
    val type: String,
    val id: String,
    val name: String,
    val owner: String?,
    val tracks: List<SpotifyTrack>
)

data class SpotifyImportResult(
    val playlistId: Long,
    val playlistName: String,
    val matchedCount: Int,
    val totalCount: Int
)

/**
 * SpotifyImportRepository — Import metadata playlist / album / track Spotify
 * dari halaman embed publik (tanpa API key, tanpa login), lalu mencocokkan
 * setiap lagu ke YouTube via [MusicRepository] dan menyimpannya sebagai playlist lokal.
 */
@Singleton
class SpotifyImportRepository @Inject constructor(
    baseClient: OkHttpClient,
    private val musicRepository: MusicRepository
) {

    companion object {
        private const val TAG = "ZmusicSpotifyImport"
        private const val EMBED_BASE = "https://open.spotify.com/embed"
        private val SUPPORTED_TYPES = setOf("playlist", "album", "track")
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124.0 Safari/537.36"

        private val URI_REGEX = Regex("""^spotify:(playlist|album|track):([A-Za-z0-9]+)$""")
        private val HOST_REGEX = Regex("""(^|\.)spotify\.com$""", RegexOption.IGNORE_CASE)
        private val ID_REGEX = Regex("""^[A-Za-z0-9]+$""")
        private val NEXT_DATA_REGEX = Regex(
            """<script id="__NEXT_DATA__" type="application/json">([\s\S]*?)</script>"""
        )
    }

    private val client = baseClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // ── 1. Parse URL / URI Spotify ──────────────────────────────────────────

    fun parseInput(input: String): Pair<String, String> {
        val s = input.trim()
        if (s.isEmpty()) throw IllegalArgumentException("Link atau URI Spotify tidak boleh kosong.")

        val uriMatch = URI_REGEX.matchEntire(s)
        if (uriMatch != null) {
            return uriMatch.groupValues[1] to uriMatch.groupValues[2]
        }

        val parsed = try {
            URI(s)
        } catch (_: Exception) {
            throw IllegalArgumentException("Bukan URL/URI Spotify yang valid.")
        }

        val host = parsed.host ?: throw IllegalArgumentException("Bukan URL/URI Spotify yang valid.")
        if (!HOST_REGEX.containsMatchIn(host)) {
            throw IllegalArgumentException("Domain tidak didukung: $host")
        }

        val segs = (parsed.path ?: "")
            .split("/")
            .filter { it.isNotBlank() }
            .toMutableList()

        if (segs.firstOrNull()?.startsWith("intl-") == true) {
            segs.removeAt(0)
        }

        val type = segs.getOrNull(0)
        val id = segs.getOrNull(1)

        if (type == null || type !in SUPPORTED_TYPES) {
            throw IllegalArgumentException("Tipe \"${type ?: "?"}\" belum didukung (playlist, album, track).")
        }
        if (id == null || !ID_REGEX.matches(id)) {
            throw IllegalArgumentException("ID Spotify tidak ditemukan di URL.")
        }

        return type to id
    }

    // ── 2. Fetch & Parse Embed HTML ─────────────────────────────────────────

    suspend fun fetchMetadata(input: String): SpotifyImportMetadata = withContext(Dispatchers.IO) {
        val (type, id) = parseInput(input)
        val embedUrl = "$EMBED_BASE/$type/$id"

        val request = Request.Builder()
            .url(embedUrl)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .get()
            .build()

        val html = try {
            client.newCall(request).execute().use { resp ->
                if (resp.code == 404) {
                    throw IllegalStateException(
                        "Konten tidak ditemukan. Kemungkinan privat, dihapus, atau ID salah."
                    )
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Spotify membalas HTTP ${resp.code}.")
                }
                resp.body?.string()
                    ?: throw IllegalStateException("Respons halaman Spotify kosong.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Gagal menghubungi Spotify: ${e.message}", e)
        }

        val match = NEXT_DATA_REGEX.find(html)
            ?: throw IllegalStateException(
                "Data tidak ditemukan di halaman. Format halaman Spotify mungkin berubah."
            )

        val data = try {
            JSONObject(match.groupValues[1])
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mem-parse data halaman Spotify.", e)
        }

        val entity = data.optJSONObject("props")
            ?.optJSONObject("pageProps")
            ?.optJSONObject("state")
            ?.optJSONObject("data")
            ?.optJSONObject("entity")
            ?: throw IllegalStateException("Halaman tidak berisi entity yang bisa diimpor.")

        val entityType = entity.optString("type").ifBlank { type }
        val name = entity.optString("name").ifBlank { entity.optString("title") }
            .ifBlank { "Spotify Import" }
        val owner = entity.optString("subtitle").takeIf { it.isNotBlank() }
            ?: extractArtists(entity).joinToString(", ").takeIf { it.isNotBlank() }

        val tracks = mutableListOf<SpotifyTrack>()
        val trackList = entity.optJSONArray("trackList")
        if (trackList != null) {
            for (i in 0 until trackList.length()) {
                val item = trackList.optJSONObject(i) ?: continue
                mapTrack(item)?.let { tracks.add(it) }
            }
        } else if (entityType == "track") {
            mapTrack(entity)?.let { tracks.add(it) }
        }

        if (tracks.isEmpty()) {
            throw IllegalStateException("Tidak ada lagu yang terbaca dari link Spotify tersebut.")
        }

        SpotifyImportMetadata(
            type = entityType,
            id = id,
            name = name,
            owner = owner,
            tracks = tracks
        )
    }

    private fun extractArtists(item: JSONObject): List<String> {
        val arr = item.optJSONArray("artists")
        if (arr != null && arr.length() > 0) {
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val n = arr.optJSONObject(i)?.optString("name")
                if (!n.isNullOrBlank()) result.add(n)
            }
            if (result.isNotEmpty()) return result
        }
        val sub = item.optString("subtitle")
        return if (sub.isNotBlank()) sub.split(", ").map { it.trim() }.filter { it.isNotEmpty() }
        else emptyList()
    }

    private fun mapTrack(item: JSONObject): SpotifyTrack? {
        val title = item.optString("title").ifBlank { item.optString("name") }.trim()
        if (title.isEmpty()) return null
        val artists = extractArtists(item)
        val durationMs = item.optLong("duration", 0L).coerceAtLeast(0L)
        return SpotifyTrack(title = title, artists = artists, durationMs = durationMs)
    }

    // ── 3. Cocokkan lagu Spotify ke YouTube & simpan ke Playlist Room ───────

    suspend fun importToPlaylist(
        input: String,
        onProgress: (done: Int, total: Int, playlistName: String) -> Unit = { _, _, _ -> }
    ): SpotifyImportResult = withContext(Dispatchers.IO) {
        val meta = fetchMetadata(input)
        val total = meta.tracks.size
        onProgress(0, total, meta.name)

        val semaphore = Semaphore(3)
        val completed = AtomicInteger(0)

        val matchedSongs: List<Song?> = coroutineScope {
            meta.tracks.map { track ->
                async {
                    semaphore.withPermit {
                        val song = findBestYouTubeMatch(track)
                        val done = completed.incrementAndGet()
                        onProgress(done, total, meta.name)
                        song
                    }
                }
            }.awaitAll()
        }

        val validSongs = matchedSongs.filterNotNull().distinctBy { it.id }
        if (validSongs.isEmpty()) {
            throw IllegalStateException("Tidak ada lagu dari \"${meta.name}\" yang berhasil dicocokkan di YouTube.")
        }

        val playlistId = musicRepository.createPlaylist(meta.name)
        for (song in validSongs) {
            musicRepository.addToPlaylist(playlistId, song)
        }

        SpotifyImportResult(
            playlistId = playlistId,
            playlistName = meta.name,
            matchedCount = validSongs.size,
            totalCount = total
        )
    }

    private suspend fun findBestYouTubeMatch(track: SpotifyTrack): Song? {
        val artistPart = track.artists.firstOrNull().orEmpty()
        val query = if (artistPart.isNotBlank()) "${track.title} $artistPart" else track.title
        return try {
            val candidates = musicRepository.search(query)
            if (candidates.isEmpty()) return null
            if (track.durationMs > 0L) {
                // Prioritaskan kandidat dengan durasi paling dekat (±15 detik)
                val closeMatch = candidates.take(5)
                    .filter { it.duration > 0L && abs(it.duration - track.durationMs) <= 15_000L }
                    .minByOrNull { abs(it.duration - track.durationMs) }
                closeMatch ?: candidates.first()
            } else {
                candidates.first()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gagal mencocokkan track Spotify: \"$query\"", e)
            null
        }
    }
}
