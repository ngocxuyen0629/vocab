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

    /** Một dòng duy nhất, kể cả khi chưa có phiên nào (COUNT = 0, SUM rỗng thành 0). */
    @Query(
        """
        SELECT COUNT(*) AS sessionCount,
               COALESCE(SUM(totalQuestions), 0) AS totalQuestions,
               COALESCE(SUM(correctCount), 0) AS correctCount,
               (SELECT COUNT(DISTINCT word) FROM quiz_answers) AS wordsPracticed,
               MAX(finishedAt) AS lastFinishedAt
        FROM quiz_sessions
        """
    )
    fun observeStats(): Flow<QuizStatsRow>

    @Query(
        """
        SELECT word, COUNT(*) AS attempts, SUM(isCorrect) AS correctCount
        FROM quiz_answers
        GROUP BY word
        HAVING SUM(isCorrect) < COUNT(*)
        ORDER BY COUNT(*) - SUM(isCorrect) DESC,
                 CAST(SUM(isCorrect) AS REAL) / COUNT(*) ASC,
                 word ASC
        LIMIT :limit
        """
    )
    fun observeWeakWords(limit: Int): Flow<List<WordQuizStatsRow>>

    @Query("DELETE FROM quiz_sessions")
    suspend fun clearAll()
}
