package com.zaaam.Zmusic.data

import com.zaaam.Zmusic.model.LyricLine
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsRepositoryTest {
    private val repository = LyricsRepository(OkHttpClient())
    // Exercise the parser without an Android runtime or HTTP request.
    private val parser = LyricsRepository::class.java
        .getDeclaredMethod("parseLrc", String::class.java)
        .apply { isAccessible = true }

    @Test
    fun expandsMultipleTimestampsAndSortsLinesByTime() {
        val lrc = """
            [ar:Test Artist]
            [01:30.50][00:15.20] Chorus
            [00:03.001] Intro
        """.trimIndent()

        assertEquals(
            listOf(
                LyricLine(3_001, "Intro"),
                LyricLine(15_200, "Chorus"),
                LyricLine(90_500, "Chorus")
            ),
            parser.invoke(repository, lrc)
        )
    }

    @Test
    fun ignoresBlankAndUntimedInput() {
        assertEquals(emptyList<LyricLine>(), parser.invoke(repository, "\n  "))
        assertEquals(emptyList<LyricLine>(), parser.invoke(repository, "[ti:Title]\nUntimed"))
    }

    @Test
    fun preservesLinesTimedToWholeSecondsOrTenths() {
        assertEquals(
            listOf(LyricLine(2_000, "Verse"), LyricLine(2_500, "Chorus")),
            parser.invoke(repository, "[00:02]Verse\n[00:02.5]Chorus")
        )
    }
}
