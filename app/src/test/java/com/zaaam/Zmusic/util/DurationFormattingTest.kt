package com.zaaam.Zmusic.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormattingTest {
    @Test
    fun playbackTimeClampsNegativeAndTruncatesSubseconds() {
        assertEquals(String.format("%d:%02d", 0, 0), (-1L).toTimeString())
        assertEquals(String.format("%d:%02d", 1, 5), 65_999L.toTimeString())
        assertEquals(String.format("%d:%02d:%02d", 1, 1, 5), 3_665_999L.toTimeString())
    }

    @Test
    fun listeningTimeKeepsOnlyHoursAndWholeMinutes() {
        assertEquals("0 menit", (-1L).toHoursMinutesString())
        assertEquals("1 menit", 119_999L.toHoursMinutesString())
        assertEquals("1 jam", 3_659_999L.toHoursMinutesString())
        assertEquals("1 jam 1 menit", 3_660_000L.toHoursMinutesString())
    }
}
