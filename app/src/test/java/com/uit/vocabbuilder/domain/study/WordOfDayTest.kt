package com.uit.vocabbuilder.domain.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordOfDayTest {
    @Test
    fun sameDay_sameWord_nextDay_nextWord() {
        assertEquals(WordOfDay.forDay(20_000), WordOfDay.forDay(20_000))
        assertNotEquals(WordOfDay.forDay(20_000), WordOfDay.forDay(20_001))
    }

    @Test
    fun cyclesThroughTheWholeListAndHandlesDaysBeforeEpoch() {
        val size = WordOfDay.WORDS.size.toLong()
        assertEquals(WordOfDay.forDay(5), WordOfDay.forDay(5 + size))
        assertTrue(WordOfDay.forDay(-1) in WordOfDay.WORDS)
    }

    @Test
    fun listHasNoDuplicatesAndOnlyLookupFriendlyWords() {
        assertEquals(WordOfDay.WORDS.size, WordOfDay.WORDS.toSet().size)
        assertTrue(WordOfDay.WORDS.all { it.matches(Regex("[a-z]+")) })
    }

    @Test
    fun epochDay_followsTheLocalMidnight() {
        val day = Days.DAY_MS
        // 23:30 UTC ở múi giờ +7 đã là ngày kế tiếp.
        assertEquals(1, Days.epochDay(now = day - 30 * 60 * 1000L, offsetMs = 7 * 60 * 60 * 1000L))
        assertEquals(0, Days.epochDay(now = day - 30 * 60 * 1000L, offsetMs = 0))
        assertEquals(-1, Days.epochDay(now = -1, offsetMs = 0))
    }
}
