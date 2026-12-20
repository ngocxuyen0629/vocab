package com.uit.vocabbuilder.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.domain.study.Days
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrefsStudyStreakTest {
    private val clock = FakeClock(0)
    private lateinit var streak: PrefsStudyStreak

    @Before
    fun setUp() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("streak-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        // Múi giờ UTC cho dễ tính: ngày n bắt đầu ở n * DAY_MS.
        streak = PrefsStudyStreak(prefs, clock) { Days.epochDay(it, offsetMs = 0) }
    }

    private fun onDay(day: Long, hour: Int = 12) {
        clock.time = day * Days.DAY_MS + hour * 60 * 60 * 1000L
    }

    @Test
    fun startsAtZero() {
        onDay(100)
        assertEquals(0, streak.current())
    }

    @Test
    fun studyingManyTimesInOneDayCountsOnce() {
        onDay(100, hour = 8)
        streak.recordStudy()
        onDay(100, hour = 22)
        streak.recordStudy()
        assertEquals(1, streak.current())
    }

    @Test
    fun consecutiveDaysBuildUpTheStreak() {
        (100L..103L).forEach { day ->
            onDay(day)
            streak.recordStudy()
        }
        assertEquals(4, streak.current())
    }

    @Test
    fun streakSurvivesTodayUntilMidnightButBreaksAfterAMissedDay() {
        onDay(100)
        streak.recordStudy()
        onDay(101)
        assertEquals(1, streak.current())
        onDay(102)
        assertEquals(0, streak.current())
    }

    @Test
    fun studyingAfterAGapStartsOver() {
        onDay(100)
        streak.recordStudy()
        onDay(101)
        streak.recordStudy()
        onDay(105)
        streak.recordStudy()
        assertEquals(1, streak.current())
    }
}
