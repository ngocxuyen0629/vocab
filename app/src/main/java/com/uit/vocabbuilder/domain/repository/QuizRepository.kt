package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import kotlinx.coroutines.flow.Flow

interface QuizRepository {
    /** Lưu phiên và câu trả lời trong một transaction khi làm xong; answers rỗng thì trả Failed. */
    suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>): SaveQuizResult
    val sessions: Flow<List<QuizSession>>
    fun sessionDetail(sessionId: Long): Flow<QuizSessionDetail?>
    suspend fun clearHistory()
}
