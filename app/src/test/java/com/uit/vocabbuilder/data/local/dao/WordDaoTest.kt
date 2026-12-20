package com.uit.vocabbuilder.data.local.dao

import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.SavedWord
import kotlinx.coroutines.flow.first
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

/** Truy vấn của bảng `saved_words`: CRUD cơ bản (issue #8), tìm/lọc/đếm/ngẫu nhiên (issue #20). */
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

    @Test
    fun getByWord_returnsRowOrNull() = runTest {
        dao.insert(word("apple"))

        assertEquals("definition of apple", dao.getByWord("apple")?.definition)
        assertNull(dao.getByWord("banana"))
    }

    @Test
    fun observeCounts_isZeroWhenEmptyThenCountsFlags() = runTest {
        assertEquals(WordCountsRow(total = 0, known = 0, favorite = 0), dao.observeCounts().first())

        dao.insert(word("a").copy(isKnown = true, isFavorite = true))
        dao.insert(word("b").copy(isKnown = true))
        dao.insert(word("c"))

        assertEquals(WordCountsRow(total = 3, known = 2, favorite = 1), dao.observeCounts().first())
    }

    @Test
    fun search_putsPrefixMatchesFirstAndCombinesFilters() = runTest {
        dao.insert(word("cat", createdAt = 1).copy(isFavorite = true, isKnown = true))
        dao.insert(word("catch", createdAt = 2).copy(isFavorite = true))
        dao.insert(word("concat", createdAt = 3).copy(isKnown = true))
        dao.insert(word("dog", createdAt = 4))

        suspend fun search(favoriteOnly: Boolean = false, known: Boolean? = null) =
            dao.search("%cat%", "cat%", favoriteOnly, known).first().map { it.word }

        assertEquals(listOf("catch", "cat", "concat"), search())
        assertEquals(listOf("cat", "concat"), search(known = true))
        assertEquals(listOf("catch"), search(known = false))
        assertEquals(listOf("cat"), search(favoriteOnly = true, known = true))
    }

    @Test
    fun updateContent_keepsEveryOtherColumn() = runTest {
        val original = word("apple").copy(phonetic = "/p/", partOfSpeech = "noun", isFavorite = true, isKnown = true)
        val id = dao.insert(original)

        assertEquals(1, dao.updateContent("apple", "new definition", "new example"))
        assertEquals(0, dao.updateContent("banana", "x", null))

        assertEquals(
            original.copy(id = id, definition = "new definition", example = "new example"),
            dao.getByWord("apple"),
        )
    }

    @Test
    fun setKnown_updatesOnlyThatWord() = runTest {
        dao.insert(word("apple"))
        dao.insert(word("banana"))

        assertEquals(1, dao.setKnown("apple", true))
        assertEquals(0, dao.setKnown("cherry", true))

        assertEquals(listOf("apple"), dao.observeAll().first().filter { it.isKnown }.map { it.word })
    }

    @Test
    fun random_respectsFiltersAndLimitWithoutRepeats() = runTest {
        (1..6).forEach { dao.insert(word("w$it").copy(isKnown = it <= 4, isFavorite = it == 1)) }

        assertEquals(3, dao.random(favoriteOnly = false, known = null, limit = 3).map { it.word }.toSet().size)
        assertEquals(
            setOf("w5", "w6"),
            dao.random(favoriteOnly = false, known = false, limit = 10).map { it.word }.toSet(),
        )
        assertEquals(listOf("w1"), dao.random(favoriteOnly = true, known = null, limit = 10).map { it.word })
    }

    @Test
    fun randomDefinitionsExcept_skipsSameMeaningAndDuplicates() = runTest {
        dao.insert(word("big").copy(definition = "large"))
        dao.insert(word("huge").copy(definition = "large"))
        dao.insert(word("tiny").copy(definition = "small"))
        dao.insert(word("little").copy(definition = "small"))
        dao.insert(word("fast").copy(definition = "quick"))

        val result = dao.randomDefinitionsExcept("big", count = 10)

        assertEquals(listOf("quick", "small"), result.sorted())
        assertEquals(1, dao.randomDefinitionsExcept("big", count = 1).size)
    }
}
