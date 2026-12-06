package com.zaaam.Zmusic.data

import android.net.Uri
import android.util.Log
import com.zaaam.Zmusic.model.LyricLine
import com.zaaam.Zmusic.model.Lyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    // FIX #7: Inject shared OkHttpClient dari AppModule.
    // newBuilder() share connection pool, override timeout lebih pendek untuk lyrics API.
    baseClient: OkHttpClient
) {

    companion object {
        private const val TAG = "ZmusicLyrics"

        // FIX #LYRICS-2: Ganti dari lrclib.net langsung ke endpoint compat-nya
        // lrcmux.dev (dikonfirmasi dari lrcmux.dev/docs — endpoint ini sengaja
        // dibuat identik protokolnya sama LRCLIB asli: query param & shape JSON
        // response sama persis, jadi parsing di bawah TIDAK perlu diubah).
        // Alasan pindah: lrclib.net kena masalah reachability yang konsisten
        // dari jaringan Indonesia (banyak device/network beda semua gagal),
        // sementara lrcmux juga fanout ke provider lain (LRCLIB, NetEase,
        // Megalobiz dll) jadi coverage-nya lebih luas dari LRCLIB doang.
        private const val LYRICS_BASE_URL = "https://api.lrcmux.dev/compat/lrclib/api/get"
    }

    private val client = baseClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // ── Lyrics: Fetch via lrcmux (LRCLIB-compatible) ───────────────────────

    // FIX #LYRICS-1: Judul dari YouTube (via NewPipeExtractor) sering bawa
    // embel-embel seperti "(Official Music Video)", "[Lyrics]", "(Audio)"
    // yang TIDAK ada di database LRCLIB. Exact/fuzzy match LRCLIB jadi gagal
    // walau lagunya sebenarnya tersedia → lirik selalu "tidak ditemukan".
    private val noiseParenRegex = Regex(
        """[\(\[][^\)\]]*(official|music\s*video|lyrics?|visualizer|audio|video|mv|hd|4k|remaster(ed)?|full\s*album|clip)[^\)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val noiseTrailingRegex = Regex(
        """\s*[-–|]\s*(official\s*)?(music\s*video|lyrics?|audio|video)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val extraSpaceRegex = Regex("""\s{2,}""")

    private fun cleanForSearch(text: String): String =
        text
            .replace(noiseParenRegex, "")
            .replace(noiseTrailingRegex, "")
            .replace(extraSpaceRegex, " ")
            .trim()

    suspend fun getLyrics(title: String, artist: String): Lyrics? = withContext(Dispatchers.IO) {
        val cleanedTitle = cleanForSearch(title).ifBlank { title }
        val cleanedArtist = cleanForSearch(artist).ifBlank { artist }

        // Coba versi yang sudah dibersihkan dulu. Kalau gagal DAN memang ada
        // perubahan dari teks asli, coba lagi pakai judul/artist mentah
        // sebagai fallback (jaga-jaga cleaning-nya kebablasan motong sesuatu
        // yang justru dibutuhkan LRCLIB).
        fetchLyrics(cleanedTitle, cleanedArtist)
            ?: if (cleanedTitle != title || cleanedArtist != artist) {
                fetchLyrics(title, artist)
            } else null
    }

    private suspend fun fetchLyrics(title: String, artist: String): Lyrics? = withContext(Dispatchers.IO) {
        try {
            val url = "$LYRICS_BASE_URL?" +
                    "artist_name=${Uri.encode(artist)}&track_name=${Uri.encode(title)}"

            val request = Request.Builder()
                .url(url)
                .header("Lrclib-Client", "Zmusic Android v1.0")
                .build()

            // FIX #8: Wrap response dalam .use {} agar body selalu di-close
            val response = client.newCall(request).execute()
            response.use { resp ->
                if (!resp.isSuccessful) return@withContext null

                val body = resp.body?.string() ?: return@withContext null
                val json = JSONObject(body)

                val plain = if (json.has("plainLyrics") && !json.isNull("plainLyrics"))
                    json.getString("plainLyrics") else ""

                val syncedRaw = if (json.has("syncedLyrics") && !json.isNull("syncedLyrics"))
                    json.getString("syncedLyrics") else ""

                if (plain.isBlank() && syncedRaw.isBlank()) return@withContext null

                val synced = parseLrc(syncedRaw)

                Lyrics(plain = plain, synced = synced)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "getLyrics gagal untuk \"$title\" - \"$artist\"", e)
            null
        }
    }

    // ── LRC Parser ─────────────────────────────────────────────────────────

    // FIX: Support multi-timestamp LRC lines seperti [00:15.20][01:30.50]Chorus
    private val lrcTimestampRegex = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})]""")

    private fun parseLrc(lrc: String): List<LyricLine> {
        if (lrc.isBlank()) return emptyList()
        val result = mutableListOf<LyricLine>()

        lrc.lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val timestamps = mutableListOf<Long>()
            var pos = 0
            while (pos < trimmed.length && trimmed[pos] == '[') {
                val match = lrcTimestampRegex.matchAt(trimmed, pos) ?: break
                val (min, sec, ms) = match.destructured
                val timeMs = min.toLong() * 60_000 +
                             sec.toLong() * 1_000 +
                             (if (ms.length == 2) ms.toLong() * 10 else ms.toLong())
                timestamps.add(timeMs)
                pos = match.range.last + 1
            }

            if (timestamps.isNotEmpty()) {
                val text = trimmed.substring(pos).trim()
                timestamps.forEach { timeMs ->
                    result.add(LyricLine(timeMs = timeMs, text = text))
                }
            }
        }

        return result.sortedBy { it.timeMs }
    }

    // ── MyMemory: Translate Lyrics ─────────────────────────────────────────

    suspend fun translateLyrics(text: String, targetLang: String = "id"): String? =
        withContext(Dispatchers.IO) {
            try {
                val maxChunkSize = 450

                if (text.length <= maxChunkSize) {
                    translateChunk(text, targetLang) ?: fallbackTranslate(text, targetLang)
                } else {
                    val chunks = splitIntoChunks(text, maxChunkSize)
                    var anyTranslated = false
                    val translatedChunks = chunks.map { chunk ->
                        val translated = translateChunk(chunk, targetLang)
                            ?: fallbackTranslate(chunk, targetLang)
                        if (translated != null) {
                            anyTranslated = true
                            translated
                        } else {
                            chunk
                        }
                    }

                    if (!anyTranslated) null else translatedChunks.joinToString("\n")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "translateLyrics gagal — coba fallback Lingva", e)
                fallbackTranslate(text, targetLang)
            }
        }

    private fun splitIntoChunks(text: String, maxChunkSize: Int): List<String> {
        val chunks = mutableListOf<String>()
        val currentChunk = StringBuilder()

        for (rawLine in text.lines()) {
            val parts = if (rawLine.length <= maxChunkSize) {
                listOf(rawLine)
            } else {
                rawLine.chunked(maxChunkSize)
            }
            for (part in parts) {
                if (currentChunk.length + part.length + 1 > maxChunkSize && currentChunk.isNotEmpty()) {
                    chunks.add(currentChunk.toString())
                    currentChunk.clear()
                }
                if (currentChunk.isNotEmpty()) currentChunk.append("\n")
                currentChunk.append(part)
            }
        }
        if (currentChunk.isNotEmpty()) {
            chunks.add(currentChunk.toString())
        }
        return chunks
    }

    // FIX #8: response.use {} untuk mencegah connection leak
    private fun translateChunk(text: String, targetLang: String): String? {
        return try {
            val url = "https://api.mymemory.translated.net/get?" +
                    "q=${Uri.encode(text)}&langpair=${Uri.encode("en|$targetLang")}"

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            val response = client.newCall(request).execute()
            response.use { resp ->
                if (!resp.isSuccessful) return null

                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)

                val responseData = json.optJSONObject("responseData")
                val translated = responseData?.optString("translatedText")

                if (translated.isNullOrBlank() || translated == text) null
                else translated
            }
        } catch (e: Exception) {
            Log.w(TAG, "translateChunk (MyMemory) gagal", e)
            null
        }
    }

    // FIX: Lingva API pakai GET /api/v1/{source}/{target}/{encodedQuery}
    private fun fallbackTranslate(text: String, targetLang: String): String? {
        return try {
            val chunks = if (text.length <= 600) listOf(text) else splitIntoChunks(text, 600)
            var anyTranslated = false
            val results = chunks.map { chunk ->
                val url = "https://lingva.ml/api/v1/auto/${Uri.encode(targetLang)}/${Uri.encode(chunk)}"
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .build()

                val response = client.newCall(request).execute()
                val translated = response.use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val json = JSONObject(body)
                    json.optString("translation").takeIf { it.isNotBlank() }
                }
                if (translated != null) {
                    anyTranslated = true
                    translated
                } else {
                    chunk
                }
            }
            if (!anyTranslated) null else results.joinToString("\n")
        } catch (e: Exception) {
            Log.w(TAG, "fallbackTranslate (Lingva) gagal — terjemahan menyerah", e)
            null
        }
    }
}
