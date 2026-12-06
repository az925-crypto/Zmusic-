package com.zaaam.Zmusic.data

import android.net.Uri
import android.util.Log
import com.zaaam.Zmusic.BuildConfig
import com.zaaam.Zmusic.model.LyricLine
import com.zaaam.Zmusic.model.Lyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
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

        // Dual-provider lyrics: coba lrclib.net dulu (cepat ~0.5s),
        // kalau gagal/terblokir ISP Indonesia otomatis fallback ke lrcmux.dev
        // (yang juga fanout ke LRCLIB, NetEase, Megalobiz).
        private val LYRICS_GET_ENDPOINTS = listOf(
            "https://lrclib.net/api/get",
            "https://api.lrcmux.dev/compat/lrclib/api/get"
        )
        private val LYRICS_SEARCH_ENDPOINTS = listOf(
            "https://lrclib.net/api/search",
            "https://api.lrcmux.dev/compat/lrclib/api/search"
        )
        private val CLIENT_HEADER =
            "Zmusic Android/${BuildConfig.VERSION_NAME} (https://github.com/az925-crypto/Zmusic-)"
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

        // 1) Exact match pada judul/artis yang sudah dibersihkan
        fetchLyricsExact(cleanedTitle, cleanedArtist)
            // 2) Exact match pada judul/artis mentah bila cleaning mengubah teks
            ?: (if (cleanedTitle != title || cleanedArtist != artist) {
                fetchLyricsExact(title, artist)
            } else null)
            // 3) Fuzzy search fallback (berguna untuk judul YouTube berformat "Artis - Judul")
            ?: fetchLyricsSearch("$cleanedArtist $cleanedTitle")
    }

    private fun parseLyricsJson(json: JSONObject): Lyrics? {
        val plain = if (json.has("plainLyrics") && !json.isNull("plainLyrics"))
            json.getString("plainLyrics") else ""

        val syncedRaw = if (json.has("syncedLyrics") && !json.isNull("syncedLyrics"))
            json.getString("syncedLyrics") else ""

        if (plain.isBlank() && syncedRaw.isBlank()) return null

        val synced = parseLrc(syncedRaw)
        return Lyrics(plain = plain, synced = synced)
    }

    private suspend fun fetchLyricsExact(title: String, artist: String): Lyrics? = withContext(Dispatchers.IO) {
        for (baseUrl in LYRICS_GET_ENDPOINTS) {
            try {
                val url = "$baseUrl?" +
                        "artist_name=${Uri.encode(artist)}&track_name=${Uri.encode(title)}"

                val request = Request.Builder()
                    .url(url)
                    .header("Lrclib-Client", CLIENT_HEADER)
                    .header("User-Agent", CLIENT_HEADER)
                    .build()

                val response = client.newCall(request).execute()
                val parsed = response.use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    parseLyricsJson(JSONObject(body))
                }
                if (parsed != null) return@withContext parsed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "fetchLyricsExact gagal ($baseUrl) untuk \"$title\" - \"$artist\"", e)
            }
        }
        null
    }

    private suspend fun fetchLyricsSearch(query: String): Lyrics? = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext null

        for (baseUrl in LYRICS_SEARCH_ENDPOINTS) {
            try {
                val url = "$baseUrl?q=${Uri.encode(trimmed)}"
                val request = Request.Builder()
                    .url(url)
                    .header("Lrclib-Client", CLIENT_HEADER)
                    .header("User-Agent", CLIENT_HEADER)
                    .build()

                val response = client.newCall(request).execute()
                val best = response.use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val arr = JSONArray(body)
                    var fallbackPlain: Lyrics? = null
                    for (i in 0 until arr.length()) {
                        val candidate = parseLyricsJson(arr.getJSONObject(i)) ?: continue
                        if (candidate.hasSynced) return@use candidate
                        if (fallbackPlain == null) fallbackPlain = candidate
                    }
                    fallbackPlain
                }
                if (best != null) return@withContext best
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "fetchLyricsSearch gagal ($baseUrl) untuk \"$trimmed\"", e)
            }
        }
        null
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

    // Fallback terjemahan: coba Google GTX endpoint dulu (cepat di jaringan mobile),
    // lalu fallback ke Lingva GET API bila perlu.
    private fun fallbackTranslate(text: String, targetLang: String): String? {
        return translateViaGtx(text, targetLang) ?: translateViaLingva(text, targetLang)
    }

    private fun translateViaGtx(text: String, targetLang: String): String? {
        return try {
            val chunks = if (text.length <= 600) listOf(text) else splitIntoChunks(text, 600)
            var anyTranslated = false
            val results = chunks.map { chunk ->
                val url = "https://translate.googleapis.com/translate_a/single?" +
                        "client=gtx&sl=auto&tl=${Uri.encode(targetLang)}&dt=t&q=${Uri.encode(chunk)}"
                val request = Request.Builder().url(url).get().build()
                val response = client.newCall(request).execute()
                val translated = response.use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val root = JSONArray(body)
                    val sentences = root.optJSONArray(0) ?: return@use null
                    val sb = StringBuilder()
                    for (i in 0 until sentences.length()) {
                        val part = sentences.optJSONArray(i)?.optString(0)
                        if (!part.isNullOrEmpty()) sb.append(part)
                    }
                    sb.toString().takeIf { it.isNotBlank() && it != chunk }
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
            Log.w(TAG, "translateViaGtx gagal — coba Lingva", e)
            null
        }
    }

    // Lingva API pakai GET /api/v1/{source}/{target}/{encodedQuery}
    private fun translateViaLingva(text: String, targetLang: String): String? {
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
