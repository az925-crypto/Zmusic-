package com.zaaam.Ztube.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Preferensi lokal sederhana: profil + Mode Samaran (incognito). */
@Singleton
class AppPrefs @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("ztube_prefs", Context.MODE_PRIVATE)

    private val _incognito = MutableStateFlow(prefs.getBoolean(KEY_INCOGNITO, false))
    val incognito: StateFlow<Boolean> = _incognito.asStateFlow()

    private val _displayName = MutableStateFlow(prefs.getString(KEY_NAME, "Tamu") ?: "Tamu")
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private val _autoplay = MutableStateFlow(prefs.getBoolean(KEY_AUTOPLAY, true))
    val autoplay: StateFlow<Boolean> = _autoplay.asStateFlow()

    fun isAutoplay(): Boolean = prefs.getBoolean(KEY_AUTOPLAY, true)

    fun setAutoplay(on: Boolean) {
        prefs.edit { putBoolean(KEY_AUTOPLAY, on) }
        _autoplay.value = on
    }

    fun isIncognito(): Boolean = prefs.getBoolean(KEY_INCOGNITO, false)

    fun setIncognito(on: Boolean) {
        prefs.edit { putBoolean(KEY_INCOGNITO, on) }
        _incognito.value = on
    }

    fun setDisplayName(name: String) {
        val n = name.trim().ifBlank { "Tamu" }
        prefs.edit { putString(KEY_NAME, n) }
        _displayName.value = n
    }

    // ── FYP: SKOR SELERA (watch-ratio) — di prefs, BUKAN DB (nol risiko wipe) ──
    // Dua peta skor: per-channel & per-keyword. Diperbarui tiap short ditonton,
    // berbobot watch-ratio (nonton lama = +, skip = −). Decay tiap sesi biar minat
    // lama meredup (recency). Disimpan sebagai "k:v,k:v" sederhana.

    private fun readScores(key: String): MutableMap<String, Float> {
        val raw = prefs.getString(key, "").orEmpty()
        val map = HashMap<String, Float>()
        for (part in raw.split(",")) {
            if (part.isBlank()) continue
            val i = part.lastIndexOf(':')
            if (i <= 0) continue
            val k = part.substring(0, i)
            val v = part.substring(i + 1).toFloatOrNull() ?: continue
            map[k] = v
        }
        return map
    }

    private fun writeScores(key: String, map: Map<String, Float>) {
        // simpan hanya yang signifikan, cap jumlah entri biar prefs ramping
        val top = map.entries
            .filter { kotlin.math.abs(it.value) >= 0.3f }
            .sortedByDescending { kotlin.math.abs(it.value) }
            .take(SCORE_CAP)
            .joinToString(",") { "${it.key}:${String.format(java.util.Locale.US, "%.2f", it.value)}" }
        prefs.edit { putString(key, top) }
    }

    fun channelScores(): Map<String, Float> = readScores(KEY_CH_SCORE)
    fun keywordScores(): Map<String, Float> = readScores(KEY_KW_SCORE)

    /**
     * Catat sinyal selera dari satu short yang ditinggalkan.
     * @param ratio dwellMs/durationMs (di-cap 1.0 oleh pemanggil)
     */
    /**
     * Catat skor selera. [strength] sudah dihitung pemanggil berdasarkan SINYAL
     * SEBENARNYA (lama nonton absolut / like / subscribe), BUKAN ratio bagi durasi
     * (yang dulu menghukum video panjang). Lihat ShortsViewModel.recordTasteFor.
     *
     * Konvensi strength:
     *   +3.0 like, +2.5 subscribe, +2.0 nonton lama (>2 mnt / loop penuh),
     *   +0.5 nonton sedang, -0.3 skip cepat (RINGAN — skip = kurang minat, BUKAN
     *   blacklist; tak pernah bikin channel/topik dilarang muncul).
     */
    fun recordTaste(channel: String, titleWords: List<String>, strength: Float) {
        val ch = channelScores().mapValues { it.value * DECAY }.toMutableMap()
        if (channel.isNotBlank() && channel != "Unknown")
            ch[channel] = ((ch[channel] ?: 0f) + strength).coerceIn(SCORE_FLOOR, SCORE_CEIL)
        writeScores(KEY_CH_SCORE, ch)

        val kw = keywordScores().mapValues { it.value * DECAY }.toMutableMap()
        for (w in titleWords) kw[w] = ((kw[w] ?: 0f) + strength).coerceIn(SCORE_FLOOR, SCORE_CEIL)
        writeScores(KEY_KW_SCORE, kw)
    }

    // ── FYP: ID short yang baru-baru ini ditampilkan (anti-ulang LINTAS relog) ──
    // Disimpan FIFO (cap SHOWN_CAP). Dipakai getFyp buat exclude → feed beda tiap buka.
    fun recentlyShownIds(): Set<String> =
        prefs.getString(KEY_SHOWN, "").orEmpty().split(",").filter { it.isNotBlank() }.toHashSet()

    fun addShownIds(ids: List<String>) {
        if (ids.isEmpty()) return
        val cur = prefs.getString(KEY_SHOWN, "").orEmpty().split(",").filter { it.isNotBlank() }
        val merged = (cur + ids).takeLast(SHOWN_CAP)
        prefs.edit { putString(KEY_SHOWN, merged.joinToString(",")) }
    }

    private companion object {
        const val KEY_INCOGNITO = "incognito"
        const val KEY_NAME = "display_name"
        const val KEY_AUTOPLAY = "autoplay"
        const val KEY_SHOWN = "fyp_shown_ids"
        const val SHOWN_CAP = 150
        const val KEY_CH_SCORE = "fyp_channel_scores"
        const val KEY_KW_SCORE = "fyp_keyword_scores"
        const val SCORE_CAP = 40
        const val DECAY = 0.97f
        const val SCORE_CEIL = 12f     // batas atas — biar 1 channel tak mendominasi selamanya
        const val SCORE_FLOOR = -3f    // batas bawah — skip tak menjerumuskan ke negatif dalam (bukan blacklist)
    }
}
