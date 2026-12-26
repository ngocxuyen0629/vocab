package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.model.WordFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedWordRepositoryImplTest {
    private lateinit var db: AppDatabase
    private val clock = FakeClock()
    private val logger = RecordingLogger()
    private lateinit var repo: SavedWordRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDb()
        repo = SavedWordRepositoryImpl(db.wordDao(), clock, logger)
    }

    @After
    fun tearDown() {
        if (db.isOpen) db.close()
    }

    private fun detail(text: String, vararg meanings: Meaning) =
        WordDetail(text = text, phonetic = "/x/", meanings = meanings.toList())

    private fun meaning(pos: String, vararg defs: String) =
        Meaning(pos, defs.map { Definition(it, "example of $it") })

    @Test
    fun save_normalizesTextAndRejectsCaseDuplicates() = runTest {
        assertEquals(SaveResult.Saved, repo.save(detail("  Apple ", meaning("noun", "a fruit"))))
        assertEquals(SaveResult.AlreadyExists, repo.save(detail("APPLE", meaning("noun", "a fruit"))))

        val words = repo.savedWords.first()
        assertEquals(listOf("apple"), words.map { it.text })
        assertTrue(repo.isSaved("Apple").first())
    }

    @Test
    fun save_takesFirstDefinitionOfFirstMeaningThatHasOne() = runTest {
        repo.save(detail("run", meaning("noun"), meaning("verb", "move fast", "operate")))

        val word = repo.savedWords.first().single()
        assertEquals("verb", word.partOfSpeech)
        assertEquals("move fast", word.definition)
        assertEquals("example of move fast", word.example)
        assertFalse(word.isFavorite)
    }

    @Test
    fun save_failsWhenThereIsNothingToSave() = runTest {
        assertEquals(SaveResult.Failed, repo.save(detail("empty", meaning("noun"))))
        assertEquals(SaveResult.Failed, repo.save(detail("   ", meaning("noun", "x"))))
        assertTrue(repo.savedWords.first().isEmpty())
    }

    @Test
    fun savedWords_newestFirstUsingInjectedClock() = runTest {
        clock.time = 100
        repo.save(detail("old", meaning("adj", "not new")))
        clock.time = 200
        repo.save(detail("new", meaning("adj", "not old")))

        assertEquals(listOf("new", "old"), repo.savedWords.first().map { it.text })
    }

    @Test
    fun delete_reportsWhetherSomethingWasDeleted() = runTest {
        repo.save(detail("cat", meaning("noun", "animal")))

        assertTrue(repo.delete(" CAT"))
        assertFalse(repo.delete("cat"))
        assertFalse(repo.isSaved("cat").first())
    }

    @Test
    fun setFavorite_onlyWorksForSavedWords() = runTest {
        assertFalse(repo.setFavorite("dog", true))

        repo.save(detail("dog", meaning("noun", "animal")))
        assertTrue(repo.setFavorite("Dog", true))
        assertEquals(listOf("dog"), repo.favoriteWords.first().map { it.text })

        assertTrue(repo.setFavorite("dog", false))
        assertTrue(repo.favoriteWords.first().isEmpty())
    }

    @Test
    fun delete_removesFavoriteMarkToo() = runTest {
        repo.save(detail("dog", meaning("noun", "animal")))
        repo.setFavorite("dog", true)
        repo.delete("dog")
        repo.save(detail("dog", meaning("noun", "animal")))

        assertFalse(repo.savedWords.first().single().isFavorite)
    }

    /** Luồng của màn Word Detail: nút Lưu/Bỏ lưu đổi trạng thái theo isSaved mà không cần collect lại. */
    @Test
    fun isSaved_updatesLiveWhenWordIsSavedAndDeleted() = runTest {
        val values = Channel<Boolean>(Channel.UNLIMITED)
        // Room phát Flow trên executor riêng, nên collect ở Dispatchers.Default thay vì thời gian ảo của runTest.
        val job = launch(Dispatchers.Default) { repo.isSaved("Hello").collect { values.send(it) } }

        assertFalse(values.receive())
        assertEquals(SaveResult.Saved, repo.save(detail("hello", meaning("interjection", "a greeting"))))
        assertTrue(values.receive())
        assertTrue(repo.delete("hello"))
        assertFalse(values.receive())

        job.cancel()
    }

    @Test
    fun save_repeatedTaps_storeOnlyOneRow() = runTest {
        val results = List(3) { repo.save(detail("Hello", meaning("interjection", "a greeting"))) }

        assertEquals(listOf(SaveResult.Saved, SaveResult.AlreadyExists, SaveResult.AlreadyExists), results)
        assertEquals(1, repo.savedWords.first().size)
    }

    @Test
    fun databaseErrors_areReturnedAsResultsNotThrown() = runTest {
        val broken = object : WordDao by db.wordDao() {
            override suspend fun insert(word: SavedWord): Long = throw SQLiteException("disk full")
            override suspend fun deleteByWord(word: String): Int = throw SQLiteException("disk full")
            override suspend fun setFavorite(word: String, favorite: Boolean): Int = throw SQLiteException("disk full")
            override suspend fun updateContent(word: String, definition: String, example: String?): Int =
                throw SQLiteException("disk full")
            override suspend fun setKnown(word: String, known: Boolean): Int = throw SQLiteException("disk full")
            override suspend fun random(favoriteOnly: Boolean, known: Boolean?, limit: Int, deckId: Long?): List<SavedWord> =
                throw SQLiteException("disk full")
            override suspend fun randomDefinitionsExcept(word: String, count: Int): List<String> =
                throw SQLiteException("disk full")
        }
        val repo = SavedWordRepositoryImpl(broken, clock, logger)

        assertEquals(SaveResult.Failed, repo.save(detail("cat", meaning("noun", "animal"))))
        assertFalse(repo.delete("cat"))
        assertFalse(repo.setFavorite("cat", true))
        assertFalse(repo.update("cat", "animal", null))
        assertFalse(repo.setKnown("cat", true))
        assertTrue(repo.studyWords().isEmpty())
        assertTrue(repo.distractors("cat").isEmpty())
        assertEquals(7, logger.errors.size)
    }

    // ---- #11: tìm kiếm, lọc, sửa, trùng ----

    /** Lưu nhanh một từ; [time] quyết định thứ tự "mới nhất trước". */
    private suspend fun saveWord(text: String, definition: String = "def of $text", time: Long = clock.time + 1) {
        clock.time = time
        assertEquals(SaveResult.Saved, repo.save(detail(text, meaning("noun", definition))))
    }

    @Test
    fun search_matchesAnywhereIgnoringCase_prefixMatchesFirst() = runTest {
        saveWord("pineapple", time = 300)
        saveWord("apple", time = 100)
        saveWord("banana", time = 200)

        assertEquals(listOf("apple", "pineapple"), repo.search(" APP ").first().map { it.text })
        assertEquals(listOf("pineapple", "banana", "apple"), repo.search("").first().map { it.text })
        assertTrue(repo.search("kiwi").first().isEmpty())
    }

    @Test
    fun search_treatsLikeWildcardsLiterally() = runTest {
        saveWord("100%")
        saveWord("snake_case")
        saveWord("snakecase")

        assertEquals(listOf("100%"), repo.search("%").first().map { it.text })
        assertEquals(listOf("snake_case"), repo.search("_").first().map { it.text })
        assertTrue(repo.search("\\").first().isEmpty())
    }

    @Test
    fun search_filtersByLearningStatusAndFavorite() = runTest {
        saveWord("known")
        saveWord("learning")
        saveWord("loved")
        repo.setKnown("known", true)
        repo.setFavorite("loved", true)

        suspend fun texts(filter: WordFilter, query: String = "") =
            repo.search(query, filter).first().map { it.text }.toSet()
        assertEquals(setOf("known", "learning", "loved"), texts(WordFilter.ALL))
        assertEquals(setOf("known"), texts(WordFilter.KNOWN))
        assertEquals(setOf("learning", "loved"), texts(WordFilter.LEARNING))
        assertEquals(setOf("loved"), texts(WordFilter.FAVORITE))
        assertEquals(setOf("learning", "loved"), texts(WordFilter.LEARNING, query = "l"))
        assertEquals(emptySet<String>(), texts(WordFilter.KNOWN, query = "lo"))
    }

    @Test
    fun counts_followSavesAndStatusChanges() = runTest {
        assertEquals(WordCounts(0, 0, 0), repo.counts.first())

        saveWord("a")
        saveWord("b")
        saveWord("c")
        repo.setKnown("a", true)
        repo.setFavorite("a", true)
        repo.setFavorite("b", true)

        val counts = repo.counts.first()
        assertEquals(WordCounts(total = 3, known = 1, favorite = 2), counts)
        assertEquals(2, counts.learning)
        assertEquals(2, counts.of(WordFilter.FAVORITE))

        repo.delete("a")
        assertEquals(WordCounts(total = 2, known = 0, favorite = 1), repo.counts.first())
    }

    @Test
    fun update_changesDefinitionAndExampleButKeepsKeyAndFlags() = runTest {
        saveWord("cat", definition = "animal")
        repo.setFavorite("cat", true)

        assertTrue(repo.update(" Cat ", "  a small pet  ", "   "))

        val word = repo.savedWords.first().single()
        assertEquals("cat", word.text)
        assertEquals("a small pet", word.definition)
        assertNull(word.example)
        assertTrue(word.isFavorite)
    }

    @Test
    fun update_rejectsBlankDefinitionAndUnsavedWord() = runTest {
        saveWord("cat", definition = "animal")

        assertFalse(repo.update("cat", "   ", "x"))
        assertFalse(repo.update("dog", "animal", null))
        assertEquals("animal", repo.savedWords.first().single().definition)
    }

    @Test
    fun setKnown_onlyWorksForSavedWords_andIsShownInWord() = runTest {
        assertFalse(repo.setKnown("cat", true))
        saveWord("cat")

        assertTrue(repo.setKnown("CAT", true))
        assertTrue(repo.savedWords.first().single().isKnown)
        assertTrue(repo.setKnown("cat", false))
        assertFalse(repo.savedWords.first().single().isKnown)
    }

    // ---- #12: yêu thích, truy vấn cho Flashcard/Quiz ----

    @Test
    fun isFavorite_followsSetFavoriteAndDelete() = runTest {
        assertFalse(repo.isFavorite("cat").first())
        saveWord("cat")
        assertFalse(repo.isFavorite("cat").first())

        repo.setFavorite("cat", true)
        assertTrue(repo.isFavorite(" Cat").first())

        repo.delete("cat")
        assertFalse(repo.isFavorite("cat").first())
    }

    @Test
    fun studyWords_respectsFilterAndLimit() = runTest {
        (1..10).forEach { saveWord("w$it") }
        repo.setKnown("w1", true)
        repo.setFavorite("w2", true)

        assertEquals(5, repo.studyWords(WordFilter.ALL, limit = 5).map { it.text }.toSet().size)
        assertEquals(10, repo.studyWords(WordFilter.ALL, limit = 50).size)
        assertEquals(listOf("w1"), repo.studyWords(WordFilter.KNOWN).map { it.text })
        assertEquals(9, repo.studyWords(WordFilter.LEARNING).size)
        assertEquals(listOf("w2"), repo.studyWords(WordFilter.FAVORITE).map { it.text })
        assertTrue(repo.studyWords(limit = 0).isEmpty())
    }

    @Test
    fun distractors_areOtherWordsDistinctDefinitions() = runTest {
        saveWord("cat", definition = "animal")
        saveWord("dog", definition = "animal") // trùng nghĩa đúng của cat: không được làm đáp án sai
        saveWord("red", definition = "a colour")
        saveWord("blue", definition = "a colour") // trùng nhau: chỉ xuất hiện một lần
        saveWord("run", definition = "move fast")

        val options = repo.distractors("Cat", count = 3)
        assertEquals(setOf("a colour", "move fast"), options.toSet())
        assertEquals(options.size, options.toSet().size)

        assertEquals(1, repo.distractors("cat", count = 1).size)
        assertTrue(repo.distractors("cat", count = 0).isEmpty())
    }

    @Test
    fun emptyDatabase_givesEmptyResultsNotErrors() = runTest {
        assertTrue(repo.search("a", WordFilter.FAVORITE).first().isEmpty())
        assertEquals(WordCounts(), repo.counts.first())
        assertTrue(repo.studyWords().isEmpty())
        assertTrue(repo.distractors("a").isEmpty())
        assertTrue(logger.errors.isEmpty())
    }

    @Test
    fun findSaved_findsNormalizedWord() = runTest {
        repo.save(detail("Hello", meaning("noun", "a greeting")))

        val found = repo.findSaved(" Hello ")

        assertEquals("hello", found?.text)
        assertEquals("a greeting", found?.meanings?.single()?.definitions?.single()?.text)
    }

    @Test
    fun findSaved_returnsNullWhenNotSaved() = runTest {
        assertNull(repo.findSaved("nope"))
    }

    @Test
    fun findSaved_returnsNullWhenDatabaseFails() = runTest {
        val broken = object : WordDao by db.wordDao() {
            override suspend fun getByWord(word: String): SavedWord? = throw SQLiteException("disk full")
        }
        val repo = SavedWordRepositoryImpl(broken, clock, logger)

        assertNull(repo.findSaved("cat"))
        assertEquals(1, logger.errors.size)
    }

    @Test
    fun review_remembered_movesUpABoxAndSchedulesTheNextReview() = runTest {
        clock.time = 1_000L
        repo.save(detail("cat", meaning("noun", "an animal")))

        assertTrue(repo.review(" Cat ", remembered = true))

        val row = db.wordDao().getByWord("cat")!!
        assertTrue(row.isKnown)
        assertEquals(1, row.reviewBox)
        assertEquals(1_000L + 24 * 60 * 60 * 1000L, row.dueAt)
    }

    @Test
    fun review_forgotten_resetsTheBoxAndRetriesSoon() = runTest {
        clock.time = 1_000L
        repo.save(detail("cat", meaning("noun", "an animal")))
        repo.review("cat", remembered = true)
        repo.review("cat", remembered = true)

        assertTrue(repo.review("cat", remembered = false))

        val row = db.wordDao().getByWord("cat")!!
        assertFalse(row.isKnown)
        assertEquals(0, row.reviewBox)
        assertEquals(1_000L + 10 * 60 * 1000L, row.dueAt)
    }

    @Test
    fun review_ofUnsavedWord_isFalse() = runTest {
        assertFalse(repo.review("ghost", remembered = true))
        assertTrue(logger.errors.isEmpty())
    }

    @Test
    fun dueWords_onlyReturnsWordsWhoseTimeHasCome_oldestFirst() = runTest {
        clock.time = 1_000L
        repo.save(detail("new", meaning("noun", "a new word")))
        repo.save(detail("later", meaning("noun", "reviewed")))
        repo.save(detail("soon", meaning("noun", "failed")))
        repo.review("later", remembered = true)
        repo.review("soon", remembered = false)

        assertEquals(listOf("new"), repo.dueWords(10).map { it.text })
        assertEquals(1, repo.dueCount().first())

        clock.time = 1_000L + 11 * 60 * 1000L
        assertEquals(listOf("new", "soon"), repo.dueWords(10).map { it.text })
        assertEquals(listOf("new"), repo.dueWords(1).map { it.text })

        clock.time = 1_000L + 2 * 24 * 60 * 60 * 1000L
        assertEquals(setOf("new", "soon", "later"), repo.dueWords(10).map { it.text }.toSet())
        assertTrue(repo.dueWords(0).isEmpty())
    }
}
