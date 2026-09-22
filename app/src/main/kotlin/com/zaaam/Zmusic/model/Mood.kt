package com.zaaam.Zmusic.model

/**
 * FIX #9: Mood enum dipindahkan ke file terpisah Mood.kt.
 * Sebelumnya didefinisikan di dalam Lyrics.kt yang tidak relevan,
 * melanggar prinsip single responsibility dan membingungkan.
 */
enum class Mood(val emoji: String, val label: String, val queries: List<String>, val iconKey: String = "music_note") {
    HAPPY("", "Happy", listOf("lagu happy vibes ceria", "happy songs upbeat"), "sentiment_happy"),
    SAD("", "Sad", listOf("lagu sedih galau terbaru", "sad song Indonesia"), "sentiment_sad"),
    ENERGETIC("", "Energetic", listOf("lagu semangat workout hype", "energetic music pump up"), "bolt"),
    CHILL("", "Chill", listOf("lagu santai lofi indonesia", "chill vibes relaxing"), "waves"),
    ROMANCE("", "Romance", listOf("lagu romantis terbaik", "love song romantic"), "favorite"),
    HYPE("", "Hype", listOf("lagu party hits indonesia", "hype music trending"), "fire")
}
