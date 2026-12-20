package com.uit.vocabbuilder.demo

import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.data.repository.QuizRepositoryImpl
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import com.uit.vocabbuilder.data.repository.SearchHistoryRepositoryImpl
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordQuizStats
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Dữ liệu demo đọc qua repository phải ra đúng các con số trên bản thiết kế (issue #20). */
@RunWith(RobolectricTestRunner::class)
class DemoSeederTest {
    private lateinit var db: AppDatabase
    private lateinit var seeder: DemoSeeder
    private val now = TimeUnit.DAYS.toMillis(20_000)

    @Before
    fun setUp() {
        db = inMemoryDb()
        seeder = DemoSeeder(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun savedTexts() = SavedWordRepositoryImpl(db.wordDao()).savedWords.first().map { it.text }

    @Test
    fun words_areNormalizedAndDefinitionsAreUnique() {
        assertTrue(DemoData.words.all { it.text == normalizeWord(it.text) })
        assertEquals(DemoData.words.size, DemoData.words.map { it.text }.toSet().size)
        assertEquals(DemoData.words.size, DemoData.words.map { it.definition }.toSet().size)
    }

    @Test
    fun seed_notebookMatchesDesign() = runTest {
        assertEquals(SeedResult.SEEDED, seeder.seed(now))

        val repo = SavedWordRepositoryImpl(db.wordDao())
        assertEquals(WordCounts(total = 40, known = 25, favorite = 6), repo.counts.first())
        assertEquals(15, repo.counts.first().learning)
        assertEquals(listOf("resilient", "serendipity", "ubiquitous"), savedTexts().take(3))
    }

    @Test
    fun seed_recentSearchesMatchDesign() = runTest {
        seeder.seed(now)

        val recent = SearchHistoryRepositoryImpl(db.searchHistoryDao()).recent(3).first()
        assertEquals(listOf("resilient", "serendipity", "vivid"), recent.map { it.text })
    }

    @Test
    fun seed_statisticsMatchDesign() = runTest {
        seeder.seed(now)

        val repo = QuizRepositoryImpl(db.quizDao())
        val stats = repo.stats.first()
        assertEquals(
            QuizStats(
                sessionCount = 3,
                totalQuestions = 30,
                correctCount = 22,
                wordsPracticed = 18,
                lastFinishedAt = now - TimeUnit.HOURS.toMillis(2),
            ),
            stats,
        )
        assertEquals(73, (stats.accuracy * 100).roundToInt())
        assertEquals(listOf(8, 6, 8), repo.sessions.first().map { it.correctCount })
        assertEquals(
            listOf(
                WordQuizStats("ubiquitous", attempts = 3, correctCount = 0),
                WordQuizStats("ephemeral", attempts = 3, correctCount = 1),
            ),
            repo.weakWords(2).first(),
        )
    }

    @Test
    fun seed_nonEmptyDatabase_isLeftUntouched() = runTest {
        db.wordDao().insert(SavedWord(word = "mine", definition = "my own word"))

        assertEquals(SeedResult.SKIPPED_NOT_EMPTY, seeder.seed(now))

        assertEquals(listOf("mine"), savedTexts())
        assertTrue(db.quizDao().observeSessions().first().isEmpty())
    }

    @Test
    fun seed_reset_replacesOldDataWithoutDuplicates() = runTest {
        db.wordDao().insert(SavedWord(word = "mine", definition = "my own word"))

        seeder.seed(now, reset = true)
        seeder.seed(now, reset = true)

        assertEquals(DemoData.words.map { it.text }, savedTexts())
        assertEquals(30, db.quizDao().observeStats().first().totalQuestions)
        assertEquals(18, db.quizDao().observeStats().first().wordsPracticed)
    }
}
