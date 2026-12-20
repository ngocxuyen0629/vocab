package com.uit.vocabbuilder.domain

import com.uit.vocabbuilder.domain.model.ReviewSchedule
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewScheduleTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun remembering_movesUpOneBoxAndWaitsLonger() {
        val expectedDays = listOf(1L, 2L, 4L, 8L, 16L, 32L)
        var box = 0
        expectedDays.forEachIndexed { i, days ->
            val step = ReviewSchedule.next(box, remembered = true, now = 1_000L)
            assertEquals(i + 1, step.box)
            assertEquals(1_000L + days * day, step.dueAt)
            box = step.box
        }
    }

    @Test
    fun remembering_inTheTopBoxStaysThere() {
        val step = ReviewSchedule.next(ReviewSchedule.MAX_BOX, remembered = true, now = 0L)
        assertEquals(ReviewSchedule.MAX_BOX, step.box)
        assertEquals(32 * day, step.dueAt)
    }

    @Test
    fun forgetting_resetsToBoxZeroAndRetriesSoon() {
        val step = ReviewSchedule.next(box = 4, remembered = false, now = 5_000L)
        assertEquals(0, step.box)
        assertEquals(5_000L + ReviewSchedule.RETRY_DELAY_MS, step.dueAt)
    }

    @Test
    fun outOfRangeBox_isClamped() {
        assertEquals(1, ReviewSchedule.next(-3, remembered = true, now = 0L).box)
        assertEquals(ReviewSchedule.MAX_BOX, ReviewSchedule.next(99, remembered = true, now = 0L).box)
    }
}
