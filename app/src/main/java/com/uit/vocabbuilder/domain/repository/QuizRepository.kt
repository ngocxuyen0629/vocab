package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.WordQuizStats
import kotlinx.coroutines.flow.Flow

interface QuizRepository {
    /** Lưu phiên và câu trả lời trong một transaction khi làm xong; answers rỗng thì trả Failed. */
    suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>): SaveQuizResult
    val sessions: Flow<List<QuizSession>>
    fun sessionDetail(sessionId: Long): Flow<QuizSessionDetail?>
    suspend fun clearHistory()

    // S4 (#15): thống kê, tự cập nhật khi lưu phiên mới hoặc xóa lịch sử
    val stats: Flow<QuizStats>
    /** Từ trả lời sai ít nhất một lần: sai nhiều nhất trước, rồi tỉ lệ đúng thấp trước. */
    fun weakWords(limit: Int = 10): Flow<List<WordQuizStats>>
}
