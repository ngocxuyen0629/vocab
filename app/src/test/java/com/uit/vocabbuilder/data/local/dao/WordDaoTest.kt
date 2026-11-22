package com.uit.vocabbuilder.data.local.dao

import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.SavedWord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Insert / delete / query cơ bản của bảng `saved_words` (issue #8). */
@RunWith(RobolectricTestRunner::class)
class WordDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: WordDao

    @Before
    fun setUp() {
        db = inMemoryDb()
        dao = db.wordDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun word(text: String, createdAt: Long = 1L) =
        SavedWord(word = text, definition = "definition of $text", createdAt = createdAt)

    @Test
    fun insert_returnsNewIdAndRowCanBeQueried() = runTest {
        val id = dao.insert(word("apple"))

        assertTrue(id > 0)
        val rows = dao.observeAll().first()
        assertEquals(listOf(id), rows.map { it.id })
        assertEquals("definition of apple", rows.single().definition)
        assertTrue(dao.observeExists("apple").first())
        assertFalse(dao.observeExists("banana").first())
    }

    @Test
    fun insert_sameWordTwice_isIgnoredAndKeepsFirstRow() = runTest {
        val first = dao.insert(word("apple", createdAt = 1))
        val second = dao.insert(word("apple", createdAt = 2).copy(definition = "other"))

        assertEquals(-1L, second)
        val row = dao.observeAll().first().single()
        assertEquals(first, row.id)
        assertEquals("definition of apple", row.definition)
        assertEquals(1L, row.createdAt)
    }

    @Test
    fun observeAll_isNewestFirst() = runTest {
        dao.insert(word("old", createdAt = 100))
        dao.insert(word("new", createdAt = 300))
        dao.insert(word("mid", createdAt = 200))

        assertEquals(listOf("new", "mid", "old"), dao.observeAll().first().map { it.word })
    }

    @Test
    fun deleteByWord_returnsRowCountAndOnlyRemovesThatWord() = runTest {
        dao.insert(word("apple"))
        dao.insert(word("banana"))

        assertEquals(1, dao.deleteByWord("apple"))
        assertEquals(0, dao.deleteByWord("apple"))
        assertEquals(listOf("banana"), dao.observeAll().first().map { it.word })
    }

    @Test
    fun deletedWord_canBeSavedAgain() = runTest {
        dao.insert(word("apple"))
        dao.deleteByWord("apple")

        assertTrue(dao.insert(word("apple")) > 0)
        assertEquals(1, dao.observeAll().first().size)
    }

    @Test
    fun setFavorite_updatesOnlySavedWords() = runTest {
        assertEquals(0, dao.setFavorite("apple", true))

        dao.insert(word("apple"))
        dao.insert(word("banana"))
        assertEquals(1, dao.setFavorite("apple", true))

        assertEquals(listOf("apple"), dao.observeFavorites().first().map { it.word })
    }
}
