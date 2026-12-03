package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.QuizDao
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.mapper.toDomain
import com.uit.vocabbuilder.data.local.mapper.toEntity
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.WordQuizStats
import com.uit.vocabbuilder.domain.repository.QuizRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Lỗi DB trong các Flow được bắt bằng `catch`: Flow phát giá trị rỗng/null rồi **kết thúc**,
 * không nhận cập nhật nữa cho tới khi màn hình collect lại (xem docs/database-schema.md).
 */
class QuizRepositoryImpl(
    private val dao: QuizDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : QuizRepository {

    override suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>): SaveQuizResult {
        if (answers.isEmpty()) return SaveQuizResult.Failed
        val rows = answers.mapIndexed { index, answer -> answer.toEntity(position = index) }
        val session = QuizSessionEntity(
            startedAt = startedAt,
            finishedAt = clock.now(),
            totalQuestions = rows.size,
            correctCount = rows.count { it.isCorrect },
        )
        return logger.guard("save quiz session failed", SaveQuizResult.Failed) {
            SaveQuizResult.Saved(dao.insertSessionWithAnswers(session, rows))
        }
    }

    override val sessions: Flow<List<QuizSession>> = dao.observeSessions()
        .map { rows -> rows.map { it.toDomain() } }
        .catch { logger.log("observe quiz sessions failed", it); emit(emptyList()) }

    override fun sessionDetail(sessionId: Long): Flow<QuizSessionDetail?> =
        dao.observeSessionWithAnswers(sessionId)
            .map { it?.toDomain() }
            .catch { logger.log("observe quiz session failed", it); emit(null) }

    override val stats: Flow<QuizStats> = dao.observeStats()
        .map { it.toDomain() }
        .catch { logger.log("observe quiz stats failed", it); emit(QuizStats()) }

    override fun weakWords(limit: Int): Flow<List<WordQuizStats>> {
        if (limit <= 0) return flowOf(emptyList())
        return dao.observeWeakWords(limit)
            .map { rows -> rows.map { it.toDomain() } }
            .catch { logger.log("observe weak words failed", it); emit(emptyList()) }
    }

    override suspend fun clearHistory() {
        logger.guard("clear quiz history failed", Unit) { dao.clearAll() }
    }
}
