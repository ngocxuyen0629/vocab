package com.uit.vocabbuilder.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.uit.vocabbuilder.VocabApp
import com.uit.vocabbuilder.domain.study.WordOfDay
import kotlinx.coroutines.flow.first

/** Mỗi ngày nhắc số từ cần ôn và từ của ngày. */
class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as VocabApp
        val due = app.savedWordRepository.dueCount().first()
        ReminderNotifier.show(applicationContext, due, WordOfDay.forTime(System.currentTimeMillis()))
        return Result.success()
    }
}
