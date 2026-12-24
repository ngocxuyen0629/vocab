package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.dao.DeckDao
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordFilter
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

@RunWith(RobolectricTestRunner::class)
class DeckRepositoryImplTest {
    private lateinit var db: AppDatabase
    private lateinit var decks: DeckRepositoryImpl
    private lateinit var words: SavedWordRepositoryImpl
    private val logger = RecordingLogger()

    @Before
    fun setUp() {
        db = inMemoryDb()
        decks = DeckRepositoryImpl(db.deckDao(), FakeClock(), logger)
        words = SavedWordRepositoryImpl(db.wordDao(), FakeClock(1_000), logger)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun create(name: String) = (decks.create(name) as DeckResult.Saved).id

    private suspend fun save(word: String, favorite: Boolean = false, known: Boolean = false, dueAt: Long = 0) =
        db.wordDao().insert(
            SavedWord(word = word, definition = "def $word", isFavorite = favorite, isKnown = known, dueAt = dueAt, createdAt = 1),
        )

    @Test
    fun create_trimsNameAndRejectsBlankLongAndDuplicateNames() = runTest {
        val id = create("  Du Lịch ")
        assertEquals(listOf(Deck(id, "Du Lịch", 0)), decks.decks.first())

        assertEquals(DeckResult.InvalidName, decks.create("   "))
        assertEquals(DeckResult.InvalidName, decks.create("x".repeat(Deck.MAX_NAME_LENGTH + 1)))
        // Có dấu nên NOCASE của SQLite không gộp được, repository phải tự so.
        assertEquals(DeckResult.NameTaken, decks.create("DU LỊCH"))
        assertEquals(1, decks.decks.first().size)
    }

    @Test
    fun rename_changesNameButNotToAnotherDecksName() = runTest {
        val ielts = create("ielts")
        create("Travel")

        assertEquals(DeckResult.Saved(ielts), decks.rename(ielts, "IELTS"))
        assertEquals(DeckResult.NameTaken, decks.rename(ielts, "travel"))
        assertEquals(DeckResult.Failed, decks.rename(999, "New"))
        assertEquals(listOf("IELTS", "Travel"), decks.decks.first().map { it.name })
    }

    @Test
    fun setDecks_replacesDecksOfAWord() = runTest {
        save("apple")
        val a = create("A")
        val b = create("B")

        assertTrue(decks.setDecks(" Apple ", setOf(a, b)))
        assertEquals(mapOf("apple" to setOf(a, b)), decks.memberships.first())
        assertTrue(decks.setDecks("apple", setOf(b)))
        assertEquals(listOf(0, 1), decks.decks.first().map { it.wordCount })

        assertFalse(decks.setDecks("unsaved", setOf(a)))
        // Bộ không tồn tại: cả thao tác bị hủy, bộ cũ của từ còn nguyên.
        assertFalse(decks.setDecks("apple", setOf(a, 999)))
        assertEquals(mapOf("apple" to setOf(b)), decks.memberships.first())
    }

    @Test
    fun deletingADeckKeepsWords_andDeletingAWordKeepsTheDeck() = runTest {
        save("apple")
        save("cat")
        val a = create("A")
        val b = create("B")
        decks.setDecks("apple", setOf(a, b))
        decks.setDecks("cat", setOf(a))

        assertTrue(decks.delete(a))
        assertFalse(decks.delete(a))
        assertEquals(2, words.savedWords.first().size)

        words.delete("apple")
        assertEquals(listOf(Deck(b, "B", 0)), decks.decks.first())
    }

    @Test
    fun wordQueriesAreLimitedToTheDeck() = runTest {
        save("apple", favorite = true)
        save("apricot", known = true, dueAt = 9_999)
        save("cat", favorite = true)
        val a = create("A")
        decks.setDecks("apple", setOf(a))
        decks.setDecks("apricot", setOf(a))

        assertEquals(setOf("apple", "apricot"), words.search("a", deckId = a).first().map { it.text }.toSet())
        assertEquals(listOf("apple"), words.search(filter = WordFilter.FAVORITE, deckId = a).first().map { it.text })
        assertEquals(WordCounts(total = 2, known = 1, favorite = 1), words.countsInDeck(a).first())
        assertEquals(listOf("apricot"), words.studyWords(WordFilter.KNOWN, deckId = a).map { it.text })
        assertEquals(listOf("apple"), words.dueWords(deckId = a).map { it.text })
        assertEquals(WordCounts(), words.countsInDeck(create("Empty")).first())
        // Không chọn bộ thì như cũ.
        assertEquals(3, words.search().first().size)
    }

    @Test
    fun databaseErrorsBecomeResults() = runTest {
        val broken = object : DeckDao by db.deckDao() {
            override suspend fun insert(deck: DeckEntity): Long = throw SQLiteException("disk full")
            override suspend fun delete(id: Long): Int = throw SQLiteException("disk full")
        }
        val repo = DeckRepositoryImpl(broken, FakeClock(), logger)
        assertEquals(DeckResult.Failed, repo.create("A"))
        assertFalse(repo.delete(1))
        assertEquals(2, logger.errors.size)
    }
}
