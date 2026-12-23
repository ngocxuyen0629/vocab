package com.uit.vocabbuilder.reminder

import com.uit.vocabbuilder.domain.study.Days
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSchedulerTest {
    private val hour = 60 * 60 * 1000L

    private fun delayAt(localHour: Double, offsetHours: Long = 0): Long {
        val now = (localHour * hour).toLong() - offsetHours * hour + 5 * Days.DAY_MS
        return ReminderScheduler.initialDelayMs(now, hour = 19, offsetMs = offsetHours * hour)
    }

    @Test
    fun beforeReminderTime_waitsUntilToday() {
        assertEquals(7 * hour, delayAt(12.0))
    }

    @Test
    fun afterReminderTime_waitsUntilTomorrow() {
        assertEquals(22 * hour, delayAt(21.0))
    }

    @Test
    fun exactlyAtReminderTime_waitsAFullDay() {
        assertEquals(24 * hour, delayAt(19.0))
    }

    @Test
    fun usesTheLocalTimeZone() {
        // 12:00 giờ địa phương ở UTC+7 vẫn còn 7 giờ nữa, dù giờ UTC là 05:00.
        assertEquals(7 * hour, delayAt(12.0, offsetHours = 7))
    }

    @Test
    fun minutesAreCounted() {
        val now = 12 * hour + 5 * Days.DAY_MS
        assertEquals(30 * 60_000L, ReminderScheduler.initialDelayMs(now, hour = 12, minute = 30, offsetMs = 0))
    }

    @Test
    fun delayIsAlwaysWithinOneDay() {
        (0..47).forEach { half ->
            val delay = delayAt(half / 2.0)
            assertTrue("$half -> $delay", delay in 1..Days.DAY_MS)
        }
    }
}
