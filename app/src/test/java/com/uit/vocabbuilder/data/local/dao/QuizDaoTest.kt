package com.uit.vocabbuilder.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.QuizAnswerEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Truy vấn và ràng buộc của `quiz_sessions` / `quiz_answers` (issue #20). */
@RunWith(RobolectricTestRunner::class)
class QuizDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: QuizDao

    @Before
    fun setUp() {
        db = inMemoryDb()
        dao = db.quizDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    /** Ghi một phiên; mỗi phần tử là (từ, trả lời đúng hay không). */
    private suspend fun insert(finishedAt: Long, vararg results: Pair<String, Boolean>): Long =
        dao.insertSessionWithAnswers(
            QuizSessionEntity(
                startedAt = finishedAt - 1,
                finishedAt = finishedAt,
                totalQuestions = results.size,
                correctCount = results.count { it.second },
            ),
            results.mapIndexed { position, (word, correct) -> answer(word, correct, position) },
        )

    private fun answer(word: String, correct: Boolean, position: Int, sessionId: Long = 0) = QuizAnswerEntity(
        sessionId = sessionId,
        position = position,
        word = word,
        chosenAnswer = if (correct) "right" else "wrong",
        correctAnswer = "right",
        isCorrect = correct,
    )

    @Test
    fun insertSessionWithAnswers_linksAnswersToTheirOwnSession() = runTest {
        val first = insert(10, "cat" to true, "run" to false)
        val second = insert(20, "blue" to true)

        val loaded = dao.observeSessionWithAnswers(first).first()!!
        assertEquals(first, loaded.session.id)
        assertEquals(listOf("cat", "run"), loaded.answers.sortedBy { it.position }.map { it.word })
        assertTrue(loaded.answers.all { it.sessionId == first })
        assertEquals(listOf("blue"), dao.observeSessionWithAnswers(second).first()!!.answers.map { it.word })
        assertNull(dao.observeSessionWithAnswers(second + 1).first())
    }

    @Test
    fun observeSessions_ordersByFinishTimeNotInsertOrder() = runTest {
        insert(30, "a" to true)
        insert(10, "a" to true)
        insert(20, "a" to true)

        assertEquals(listOf(30L, 20L, 10L), dao.observeSessions().first().map { it.finishedAt })
    }

    @Test
    fun insertAnswers_withoutSession_violatesForeignKey() = runTest {
        val error = runCatching { dao.insertAnswers(listOf(answer("cat", true, position = 0, sessionId = 99))) }

        assertTrue(error.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun observeStats_emptyTableStillGivesOneZeroRow() = runTest {
        assertEquals(
            QuizStatsRow(sessionCount = 0, totalQuestions = 0, correctCount = 0, wordsPracticed = 0, lastFinishedAt = null),
            dao.observeStats().first(),
        )
    }

    @Test
    fun observeStats_countsRepeatedWordOnce() = runTest {
        insert(20, "cat" to true, "run" to false)
        insert(10, "cat" to false, "blue" to true)

        assertEquals(
            QuizStatsRow(sessionCount = 2, totalQuestions = 4, correctCount = 2, wordsPracticed = 3, lastFinishedAt = 20),
            dao.observeStats().first(),
        )
    }

    @Test
    fun observeWeakWords_breaksTiesByAccuracyThenAlphabet() = runTest {
        insert(10, "half" to false, "zero-b" to false, "zero-a" to false, "good" to true, "worst" to false)
        insert(20, "half" to true, "worst" to false)

        val weak = dao.observeWeakWords(limit = 10).first()

        // worst sai 2; ba từ còn lại cùng sai 1: tỉ lệ đúng thấp trước, rồi theo bảng chữ cái.
        assertEquals(listOf("worst", "zero-a", "zero-b", "half"), weak.map { it.word })
        assertEquals(WordQuizStatsRow("half", attempts = 2, correctCount = 1), weak.last())
        assertEquals(listOf("worst", "zero-a"), dao.observeWeakWords(limit = 2).first().map { it.word })
    }

    @Test
    fun clearAll_cascadesToAnswers() = runTest {
        insert(10, "cat" to false)

        dao.clearAll()

        assertTrue(dao.observeSessions().first().isEmpty())
        // weakWords chỉ đọc quiz_answers, nên rỗng nghĩa là câu trả lời đã bị xóa theo.
        assertTrue(dao.observeWeakWords(10).first().isEmpty())
    }
}
