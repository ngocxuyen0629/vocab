package com.uit.vocabbuilder.reminder

import android.content.Context
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.uit.vocabbuilder.domain.study.Days
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Đặt lịch nhắc học mỗi ngày lúc [REMINDER_HOUR] giờ địa phương. */
object ReminderScheduler {
    const val REMINDER_HOUR = 19
    private const val WORK_NAME = "daily_reminder"

    /** Gọi mỗi lần mở app; KEEP nên lịch đã có thì giữ nguyên, không đặt lại giờ. */
    fun schedule(context: Context, now: Long = System.currentTimeMillis()) {
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMs(now), TimeUnit.MILLISECONDS)
            .build()
        try {
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        } catch (e: IllegalStateException) {
            // WorkManager chưa khởi tạo (vd. môi trường test): nhắc nhở chỉ là phần phụ, không để app hỏng.
            Log.w("ReminderScheduler", "Cannot schedule daily reminder", e)
        }
    }

    /** Thời gian chờ tới lần [hour]:00 kế tiếp theo giờ địa phương (luôn trong (0, 24h]). */
    fun initialDelayMs(
        now: Long,
        hour: Int = REMINDER_HOUR,
        offsetMs: Long = TimeZone.getDefault().getOffset(now).toLong(),
    ): Long {
        val local = now + offsetMs
        val todayAtHour = Math.floorDiv(local, Days.DAY_MS) * Days.DAY_MS + hour * 60 * 60 * 1000L
        val delay = todayAtHour - local
        return if (delay > 0) delay else delay + Days.DAY_MS
    }
}
