package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.ProgressDao
import com.uit.vocabbuilder.domain.model.ProgressBuckets
import com.uit.vocabbuilder.domain.model.QuizScore
import com.uit.vocabbuilder.domain.model.ReviewSchedule
import com.uit.vocabbuilder.domain.model.StudyProgress
import com.uit.vocabbuilder.domain.repository.ProgressRepository
import com.uit.vocabbuilder.domain.study.Days
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ProgressRepositoryImpl(
    private val dao: ProgressDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
    private val dayOf: (Long) -> Long = Days::epochDay,
) : ProgressRepository {

    override val progress: Flow<StudyProgress> = flow {
        val now = clock.now()
        val today = dayOf(now)
        // Lấy dư một tuần; mốc nằm ngoài các khoảng cần vẽ bị bỏ khi gộp.
        val from = now - (WEEKS + 1) * 7 * Days.DAY_MS
        emitAll(
            combine(dao.observeCreatedAt(from), dao.observeScores(from), dao.observeBoxes()) { created, rows, boxes ->
                val scores = rows.map { QuizScore(it.finishedAt, it.correctCount, it.totalQuestions) }
                val byBox = boxes.associate { it.box to it.count }
                StudyProgress(
                    newWordsByWeek = ProgressBuckets.newWordsByWeek(created, today, WEEKS, dayOf),
                    accuracyByDay = ProgressBuckets.accuracyByDay(scores, today, DAYS, dayOf),
                    accuracyByWeek = ProgressBuckets.accuracyByWeek(scores, today, WEEKS, dayOf),
                    wordsByBox = (0..ReviewSchedule.MAX_BOX).map { byBox[it] ?: 0 },
                )
            },
        )
    }.catch { logger.log("observe progress failed", it); emit(StudyProgress()) }

    companion object {
        const val WEEKS = 8
        const val DAYS = 7
    }
}
