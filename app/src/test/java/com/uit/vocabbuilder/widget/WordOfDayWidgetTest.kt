package com.uit.vocabbuilder.widget

import com.uit.vocabbuilder.domain.study.Days
import com.uit.vocabbuilder.domain.study.WordOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordOfDayWidgetTest {
    private val hour = 60 * 60 * 1000L
    private val day = Days.DAY_MS

    @Test
    fun showsTheSameWordAsTheReminder() {
        val now = 20_000 * day + 5 * hour
        assertEquals(WordOfDay.forTime(now), WordOfDayWidget.wordAt(now))
    }

    @Test
    fun wordChangesAfterTheRefreshTime() {
        val now = 20_000 * day + 10 * hour
        val refresh = WordOfDayWidget.nextRefreshAt(now, offsetMs = 0)
        assertNotEquals(WordOfDayWidget.wordAt(now), WordOfDayWidget.wordAt(refresh))
        assertEquals(WordOfDay.forDay(20_001), WordOfDayWidget.wordAt(refresh))
    }

    @Test
    fun refreshesJustAfterLocalMidnight() {
        // 22:00 ở UTC: nửa đêm kế tiếp sau 2 giờ, cộng 1 phút dự phòng.
        val now = 20_000 * day + 22 * hour
        assertEquals(now + 2 * hour + 60_000, WordOfDayWidget.nextRefreshAt(now, offsetMs = 0))
    }

    @Test
    fun usesTheLocalTimeZone() {
        // UTC+7, 12:00 địa phương = 05:00 UTC: còn 12 giờ tới nửa đêm địa phương.
        val offset = 7 * hour
        val now = 20_000 * day + 5 * hour
        assertEquals(now + 12 * hour + 60_000, WordOfDayWidget.nextRefreshAt(now, offset))
    }

    @Test
    fun justAfterMidnightWaitsForTheNextOne() {
        val now = 20_000 * day + 30_000
        val next = WordOfDayWidget.nextRefreshAt(now, offsetMs = 0)
        assertTrue(next > now)
        assertTrue(next - now <= day + 60_000)
        // Mới qua nửa đêm: lần làm mới kế tiếp là của ngày hôm sau.
        assertEquals(WordOfDay.forDay(20_001), WordOfDayWidget.wordAt(next))
    }

    @Test
    fun refreshIsAlwaysInTheFutureAndWithinAboutADay() {
        (0..47).forEach { half ->
            val now = 20_000 * day + half * hour / 2
            val delay = WordOfDayWidget.nextRefreshAt(now, offsetMs = 7 * hour) - now
            assertTrue("delay=$delay at half=$half", delay in 1..(day + 60_000))
        }
    }
}
