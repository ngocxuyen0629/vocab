package com.uit.vocabbuilder.reminder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.uit.vocabbuilder.domain.settings.AppSettings
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Kiểm tra lịch thật trong WorkManager: tắt thì hủy, đổi giờ thì đặt lại, mở app lại thì giữ nguyên. */
@RunWith(RobolectricTestRunner::class)
class ReminderSchedulerWorkTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = WorkManagerTestInitHelper.initializeTestWorkManager(context)

    private fun active(): List<WorkInfo> = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get().filter { !it.state.isFinished }

    @Test
    fun turningOff_cancelsTheReminder() {
        ReminderScheduler.ensureScheduled(context, AppSettings())
        assertEquals(1, active().size)
        ReminderScheduler.reschedule(context, AppSettings(reminderEnabled = false))
        assertTrue(active().isEmpty())
    }

    @Test
    fun disabledReminder_isNotScheduledOnAppStart() {
        ReminderScheduler.ensureScheduled(context, AppSettings(reminderEnabled = false))
        assertTrue(active().isEmpty())
    }

    @Test
    fun changingTime_replacesTheSchedule() {
        ReminderScheduler.ensureScheduled(context, AppSettings())
        val old = active().single()
        ReminderScheduler.reschedule(context, AppSettings(reminderHour = 7, reminderMinute = 30))
        val new = active().single()
        assertNotEquals(old.id, new.id)
        val expected = ReminderScheduler.initialDelayMs(System.currentTimeMillis(), 7, 30)
        assertTrue(abs(expected - new.initialDelayMillis) < TimeUnit.MINUTES.toMillis(1))
    }

    @Test
    fun openingTheAppAgain_keepsTheSchedule() {
        ReminderScheduler.ensureScheduled(context, AppSettings())
        val id = active().single().id
        ReminderScheduler.ensureScheduled(context, AppSettings())
        assertEquals(id, active().single().id)
    }
}
