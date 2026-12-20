package com.zaaam.Zmusic.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    private val checker = UpdateChecker()

    @Test
    fun comparesVersionComponentsNumerically() {
        assertTrue(checker.isNewerVersion("v2.10.0", "2.9.9"))
        assertFalse(checker.isNewerVersion("2.4.9", "V2.5.0"))
    }

    @Test
    fun treatsMissingComponentsAsZero() {
        assertFalse(checker.isNewerVersion("2.5.0", "2.5"))
        assertFalse(checker.isNewerVersion("2.5", "2.5.0"))
    }

    @Test
    fun comparesPatchVersionsEvenWithBuildMetadata() {
        assertTrue(checker.isNewerVersion("v2.5.1+build", "2.5.0"))
        assertFalse(checker.isNewerVersion("2.5.1", "2.5.2+build"))
    }

    @Test
    fun ignoresNumbersInBuildMetadata() {
        assertFalse(checker.isNewerVersion("2.5.0+build.7", "2.5.0"))
    }
}
