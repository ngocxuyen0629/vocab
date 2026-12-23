package com.uit.vocabbuilder.reminder

import android.content.Context
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.study.Days
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Đặt lịch nhắc học mỗi ngày theo giờ chọn ở màn Cài đặt (giờ địa phương). */
object ReminderScheduler {
    internal const val WORK_NAME = "daily_reminder"

    /** Gọi mỗi lần mở app: KEEP nên lịch đã có thì giữ nguyên, không đặt lại giờ. */
    fun ensureScheduled(context: Context, settings: AppSettings) =
        apply(context, settings, ExistingPeriodicWorkPolicy.KEEP)

    /** Gọi khi người dùng đổi cài đặt nhắc: hủy lịch cũ, đặt lại theo giờ mới (hoặc tắt hẳn). */
    fun reschedule(context: Context, settings: AppSettings) =
        apply(context, settings, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)

    private fun apply(context: Context, settings: AppSettings, policy: ExistingPeriodicWorkPolicy) {
        try {
            val workManager = WorkManager.getInstance(context)
            if (settings.reminderEnabled) {
                workManager.enqueueUniquePeriodicWork(WORK_NAME, policy, request(settings))
            } else {
                workManager.cancelUniqueWork(WORK_NAME)
            }
        } catch (e: IllegalStateException) {
            // WorkManager chưa khởi tạo (vd. môi trường test): nhắc nhở chỉ là phần phụ, không để app hỏng.
            Log.w("ReminderScheduler", "Cannot schedule daily reminder", e)
        }
    }

    private fun request(settings: AppSettings): PeriodicWorkRequest {
        val delay = initialDelayMs(System.currentTimeMillis(), settings.reminderHour, settings.reminderMinute)
        return PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
    }

    /** Thời gian chờ tới lần [hour]:[minute] kế tiếp theo giờ địa phương (luôn trong (0, 24h]). */
    fun initialDelayMs(
        now: Long,
        hour: Int,
        minute: Int = 0,
        offsetMs: Long = TimeZone.getDefault().getOffset(now).toLong(),
    ): Long {
        val local = now + offsetMs
        val todayAtTime = Math.floorDiv(local, Days.DAY_MS) * Days.DAY_MS + (hour * 60 + minute) * 60_000L
        val delay = todayAtTime - local
        return if (delay > 0) delay else delay + Days.DAY_MS
    }
}
