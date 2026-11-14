package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.uit.vocabbuilder.data.local.entity.QuizAnswerEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionWithAnswers
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {
    @Insert
    suspend fun insertSession(session: QuizSessionEntity): Long

    @Insert
    suspend fun insertAnswers(answers: List<QuizAnswerEntity>)

    /** Ghi phiên và câu trả lời trong một transaction; trả về id phiên. */
    @Transaction
    suspend fun insertSessionWithAnswers(
        session: QuizSessionEntity,
        answers: List<QuizAnswerEntity>,
    ): Long {
        val sessionId = insertSession(session)
        insertAnswers(answers.map { it.copy(sessionId = sessionId) })
        return sessionId
    }

    @Query("SELECT * FROM quiz_sessions ORDER BY finishedAt DESC")
    fun observeSessions(): Flow<List<QuizSessionEntity>>

    @Transaction
    @Query("SELECT * FROM quiz_sessions WHERE id = :sessionId")
    fun observeSessionWithAnswers(sessionId: Long): Flow<QuizSessionWithAnswers?>

    @Query("DELETE FROM quiz_sessions")
    suspend fun clearAll()
}
