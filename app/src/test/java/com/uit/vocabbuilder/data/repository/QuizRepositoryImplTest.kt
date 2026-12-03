package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.local.dao.QuizDao
import com.uit.vocabbuilder.data.local.dao.QuizStatsRow
import com.uit.vocabbuilder.data.local.dao.WordQuizStatsRow
import com.uit.vocabbuilder.data.local.entity.QuizAnswerEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.domain.model.QuizAnswer
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.WordQuizStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuizRepositoryImplTest {
    private lateinit var db: AppDatabase
    private val clock = FakeClock(time = 5_000)
    private val logger = RecordingLogger()
    private lateinit var repo: QuizRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDb()
        repo = QuizRepositoryImpl(db.quizDao(), clock, logger)
    }

    @After
    fun tearDown() {
        if (db.isOpen) db.close()
    }

    private val answers = listOf(
        QuizAnswerInput("Cat", chosenAnswer = "animal", correctAnswer = "animal"),
        QuizAnswerInput("run", chosenAnswer = "sleep", correctAnswer = "move fast"),
        QuizAnswerInput("blue", chosenAnswer = "a colour", correctAnswer = "a colour"),
    )

    private fun countAnswerRows(): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM quiz_answers").use {
            it.moveToFirst()
            it.getInt(0)
        }

    @Test
    fun saveSession_computesScoreAndKeepsAnswerOrder() = runTest {
        val result = repo.saveSession(startedAt = 4_000, answers = answers)

        val id = (result as SaveQuizResult.Saved).sessionId
        val detail = repo.sessionDetail(id).first()!!
        assertEquals(QuizSession(id, startedAt = 4_000, finishedAt = 5_000, totalQuestions = 3, correctCount = 2), detail.session)
        assertEquals(
            listOf(
                QuizAnswer(0, "cat", "animal", "animal", isCorrect = true),
                QuizAnswer(1, "run", "sleep", "move fast", isCorrect = false),
                QuizAnswer(2, "blue", "a colour", "a colour", isCorrect = true),
            ),
            detail.answers,
        )
    }

    @Test
    fun saveSession_rejectsEmptyAnswers() = runTest {
        assertEquals(SaveQuizResult.Failed, repo.saveSession(startedAt = 1, answers = emptyList()))
        assertTrue(repo.sessions.first().isEmpty())
    }

    @Test
    fun sessions_newestFirst() = runTest {
        clock.time = 10
        repo.saveSession(1, answers)
        clock.time = 20
        repo.saveSession(2, answers)

        assertEquals(listOf(20L, 10L), repo.sessions.first().map { it.finishedAt })
    }

    @Test
    fun sessionDetail_unknownIdIsNull() = runTest {
        assertNull(repo.sessionDetail(42).first())
    }

    @Test
    fun clearHistory_alsoDeletesAnswers() = runTest {
        repo.saveSession(1, answers)
        assertEquals(3, countAnswerRows())

        repo.clearHistory()

        assertTrue(repo.sessions.first().isEmpty())
        assertEquals(0, countAnswerRows())
    }

    @Test
    fun answersSurviveDeletingTheSavedWord() = runTest {
        val id = (repo.saveSession(1, answers) as SaveQuizResult.Saved).sessionId
        db.wordDao().deleteByWord("cat")

        assertEquals("cat", repo.sessionDetail(id).first()!!.answers.first().text)
    }

    @Test
    fun saveSession_isAtomic() = runTest {
        // Hai câu cùng position vi phạm unique index nên câu thứ hai lỗi;
        // transaction phải hủy luôn phiên đã ghi.
        val dao = db.quizDao()
        val session = QuizSessionEntity(
            startedAt = 1, finishedAt = 2, totalQuestions = 2, correctCount = 0,
        )
        val dup = QuizAnswerEntity(
            sessionId = 0, position = 0, word = "a", chosenAnswer = "x", correctAnswer = "y", isCorrect = false,
        )
        runCatching { dao.insertSessionWithAnswers(session, listOf(dup, dup)) }

        assertTrue(repo.sessions.first().isEmpty())
        assertEquals(0, countAnswerRows())
    }

    @Test
    fun stats_emptyWhenNoSessions() = runTest {
        val stats = repo.stats.first()

        assertEquals(QuizStats(), stats)
        assertEquals(0f, stats.accuracy)
    }

    @Test
    fun stats_sumsAllSessions() = runTest {
        clock.time = 10
        repo.saveSession(1, answers) // 2/3 đúng
        clock.time = 20
        repo.saveSession(
            2,
            listOf(
                QuizAnswerInput("CAT ", chosenAnswer = "plant", correctAnswer = "animal"),
                QuizAnswerInput("tree", chosenAnswer = "plant", correctAnswer = "plant"),
            ),
        ) // 1/2 đúng

        val stats = repo.stats.first()
        assertEquals(
            QuizStats(sessionCount = 2, totalQuestions = 5, correctCount = 3, wordsPracticed = 4, lastFinishedAt = 20),
            stats,
        )
        assertEquals(2, stats.wrongCount)
        assertEquals(0.6f, stats.accuracy, 1e-6f)
    }

    @Test
    fun stats_updateAfterSaveAndClear() = runTest {
        repo.saveSession(1, answers)
        assertEquals(1, repo.stats.first().sessionCount)

        repo.clearHistory()
        assertEquals(QuizStats(), repo.stats.first())
    }

    @Test
    fun sessionAccuracy_isCorrectOverTotal() = runTest {
        repo.saveSession(1, answers)

        assertEquals(2f / 3, repo.sessions.first().single().accuracy, 1e-6f)
    }

    @Test
    fun weakWords_mostMistakesFirstAndSkipsAlwaysCorrect() = runTest {
        fun wrong(word: String) = QuizAnswerInput(word, chosenAnswer = "x", correctAnswer = "y")
        fun right(word: String) = QuizAnswerInput(word, chosenAnswer = "y", correctAnswer = "y")
        repo.saveSession(1, listOf(wrong("run"), right("cat"), wrong("Dog"), right("sun")))
        repo.saveSession(2, listOf(wrong("run"), right("cat"), right("dog"), wrong("sun")))
        repo.saveSession(3, listOf(right("run"), wrong("bee")))

        assertEquals(
            listOf(
                WordQuizStats("run", attempts = 3, correctCount = 1), // sai 2 lần
                WordQuizStats("bee", attempts = 1, correctCount = 0), // sai 1, đúng 0%
                WordQuizStats("dog", attempts = 2, correctCount = 1), // sai 1, đúng 50%, d < s
                WordQuizStats("sun", attempts = 2, correctCount = 1),
            ),
            repo.weakWords().first(),
        )
        assertEquals(listOf("run", "bee"), repo.weakWords(limit = 2).first().map { it.text })
        assertTrue(repo.weakWords(limit = 0).first().isEmpty())
    }

    @Test
    fun statsErrors_emitEmptyValues() = runTest {
        val broken = object : QuizDao by db.quizDao() {
            override fun observeStats() = flow<QuizStatsRow> { throw SQLiteException("corrupt") }
            override fun observeWeakWords(limit: Int) =
                flow<List<WordQuizStatsRow>> { throw SQLiteException("corrupt") }
        }
        val repo = QuizRepositoryImpl(broken, clock, logger)

        assertEquals(QuizStats(), repo.stats.first())
        assertTrue(repo.weakWords().first().isEmpty())
        assertEquals(2, logger.errors.size)
    }

    @Test
    fun databaseErrors_areReturnedAsResultsNotThrown() = runTest {
        val broken = object : QuizDao by db.quizDao() {
            override suspend fun insertSessionWithAnswers(
                session: QuizSessionEntity,
                answers: List<QuizAnswerEntity>,
            ): Long = throw SQLiteException("disk full")
            override suspend fun clearAll() = throw SQLiteException("disk full")
        }
        val repo = QuizRepositoryImpl(broken, clock, logger)

        assertEquals(SaveQuizResult.Failed, repo.saveSession(1, answers))
        repo.clearHistory()
        assertEquals(2, logger.errors.size)
    }
}
