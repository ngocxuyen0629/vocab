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
import com.uit.vocabbuilder.domain.model.WordDetail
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
        }
        val repo = SavedWordRepositoryImpl(broken, clock, logger)

        assertEquals(SaveResult.Failed, repo.save(detail("cat", meaning("noun", "animal"))))
        assertFalse(repo.delete("cat"))
        assertFalse(repo.setFavorite("cat", true))
        assertEquals(3, logger.errors.size)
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
}
