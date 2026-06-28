package com.zaaam.Ztube.data

import com.zaaam.Ztube.model.Video

/**
 * Filter kualitas feed FYP — fungsi MURNI (tak menyentuh DB / state).
 *
 * Dua tujuan, menyerang dua keluhan langsung:
 *   1. "bahasa nggak jelas mana"  → filter aksara asing ADAPTIF
 *   2. "video lama/jadul"         → bias kesegaran dari uploadedText
 *
 * Semua heuristik lokal & murah. Tidak ada panggilan jaringan, tidak ada
 * perubahan skema. Aman dipakai/dilepas kapan saja.
 */
object FypFilters {

    // ── 1. FILTER BAHASA (adaptif) ───────────────────────────────────────────
    //
    // Buang judul yang DIDOMINASI aksara non-Latin (CJK/Korea/Arab/Thai/Cyrillic),
    // TAPI hanya untuk script yang TIDAK pernah muncul di selera user.
    // Jadi kalau user memang nonton konten Korea, Korea tidak ikut dibuang.

    enum class Script { LATIN, CJK, KOREAN, ARABIC, THAI, CYRILLIC, OTHER }

    private fun scriptOf(ch: Char): Script = when (ch.code) {
        in 0x3040..0x30FF, in 0x4E00..0x9FFF, in 0x3400..0x4DBF -> Script.CJK      // JP kana + Han
        in 0xAC00..0xD7AF, in 0x1100..0x11FF -> Script.KOREAN
        in 0x0600..0x06FF, in 0x0750..0x077F -> Script.ARABIC
        in 0x0E00..0x0E7F -> Script.THAI
        in 0x0400..0x04FF -> Script.CYRILLIC
        in 0x0041..0x007A, in 0x00C0..0x024F -> Script.LATIN                       // A-z + Latin ext
        else -> Script.OTHER
    }

    /** Script dominan di antara karakter "berhuruf" (abaikan spasi/emoji/angka/tanda). */
    private fun dominantScript(text: String): Script {
        val counts = HashMap<Script, Int>()
        for (ch in text) {
            if (!ch.isLetter()) continue
            val s = scriptOf(ch)
            if (s == Script.OTHER) continue
            counts[s] = (counts[s] ?: 0) + 1
        }
        return counts.maxByOrNull { it.value }?.key ?: Script.LATIN
    }

    /**
     * @param tasteScripts script yang PERNAH muncul di tontonan user (selalu sertakan LATIN).
     *   Video dengan script dominan di luar himpunan ini akan dibuang.
     */
    fun filterLanguage(videos: List<Video>, tasteScripts: Set<Script>): List<Video> {
        val allowed = tasteScripts + Script.LATIN
        return videos.filter { dominantScript(it.title) in allowed }
    }

    /** Bangun himpunan script dari judul-judul yang disukai (buat parameter di atas). */
    fun scriptsFromTitles(titles: List<String>): Set<Script> =
        titles.map { dominantScript(it) }.toSet() + Script.LATIN

    // ── 2. BIAS KESEGARAN ─────────────────────────────────────────────────────
    //
    // uploadedText contoh: "3 hari yang lalu", "5 tahun lalu", "2 weeks ago".
    // Tak ada sort-by-date di NewPipe → pakai teks ini sebagai sinyal kasar.

    /** true jika video terindikasi LAMA (≥ ~1 tahun). Null/again tak dikenal → dianggap tidak lama. */
    fun isStale(v: Video): Boolean {
        val t = v.uploadedText?.lowercase() ?: return false
        return "tahun" in t || "year" in t      // "x tahun lalu" / "x years ago"
    }

    /**
     * Skor kesegaran 0..3 untuk sorting ringan (makin tinggi makin baru).
     * Dipakai sebagai pengurut sekunder, bukan filter keras.
     */
    fun freshnessRank(v: Video): Int {
        val t = v.uploadedText?.lowercase() ?: return 1   // tak diketahui → netral
        return when {
            "jam" in t || "hour" in t || "menit" in t || "minute" in t -> 3
            "hari" in t || "day" in t -> 3
            "minggu" in t || "week" in t -> 2
            "bulan" in t || "month" in t -> 2
            "tahun" in t || "year" in t -> 0
            else -> 1
        }
    }

    /**
     * Terapkan bias kesegaran ke daftar:
     *  - buang yang stale HANYA jika hasil non-stale masih cukup (≥ minKeep),
     *    biar feed tak jadi kosong saat semua kebetulan lama.
     *  - lalu stable-sort: yang lebih baru naik (tanpa mengacak total — variasi
     *    tetap dijaga pemanggil lewat shuffle sebelum ini).
     */
    fun biasFreshness(videos: List<Video>, minKeep: Int = 10): List<Video> {
        val nonStale = videos.filterNot { isStale(it) }
        val base = if (nonStale.size >= minKeep) nonStale else videos
        return base.sortedByDescending { freshnessRank(it) }
    }

    // ── 3. EKSTRAKSI KEYWORD DARI JUDUL ──────────────────────────────────────
    //
    // Ambil kata "bermakna" dari judul (buang stopword & token pendek/angka).
    // Dipakai untuk: (a) update skor keyword, (b) menyusun query topik.

    private val STOPWORDS = setOf(
        // Indonesia
        "yang","dan","di","ke","dari","ini","itu","untuk","dengan","aku","kamu","saya",
        "gua","gue","lo","lu","ga","gak","nggak","tidak","ada","jadi","biar","kalau","kalo",
        "buat","pas","saat","udah","sudah","lagi","aja","saja","nih","sih","dong","kok","banget",
        "guys","kita","yuk","part","full","versi",
        // English
        "the","a","an","of","to","in","for","with","on","and","or","my","your","you","i","is",
        "are","this","that","it","at","be","as","vs","how","what","why","when","they","we",
        "best","top","most","get","got","make","made","new","now","day","days","one","only",
        // ── TAG SPAM / generik khas SHORTS (sumber keyword sampah di logcat) ──
        "shorts","short","shortvideo","shortsvideo","shortsbeta","shortsfeed","shortsviral",
        "video","videos","viral","official","fyp","foryou","foryoupage","trending",
        "subscribe","like","channel","youtube","ytshorts","reels","tiktok",
        // kata non-topik yang sering jadi keyword nyasar (sumber "intro semua")
        "intro","outro","montage","trailer","teaser","edit","compilation"
    )

    fun keywordsFromTitle(title: String): List<String> =
        title.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")   // buang simbol/emoji/aksara non-Latin & '#'
            .split(Regex("\\s+"))
            // min 4 huruf (buang "isn"/"tadc"), bukan angka murni, bukan stopword/tag
            .filter { it.length in 4..18 && it !in STOPWORDS && !it.all { c -> c.isDigit() } }
            .distinct()

    /**
     * Susun query topik dari skor keyword teratas. Mengembalikan beberapa query
     * pendek (2 kata) — gabungan kata berskor tinggi → mengarah ke topik, BUKAN
     * channel. Ini yang menggantikan "<nama channel> shorts" agar tak muter di
     * channel yang sama dan tak terseret bahasa nama channel.
     */
    fun topicQueries(keywordScores: Map<String, Float>, max: Int = 3): List<String> {
        val top = keywordScores.entries
            .filter { it.value > 0f }
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)
        if (top.isEmpty()) return emptyList()
        // pasangkan kata-kata teratas → query 2-kata, plus 1 query kata tunggal teratas
        val out = mutableListOf<String>()
        var i = 0
        while (i + 1 < top.size && out.size < max) { out.add("${top[i]} ${top[i + 1]}"); i += 2 }
        if (out.size < max) out.add(top.first())
        return out.distinct().take(max)
    }
}

