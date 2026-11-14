package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.local.dao.SearchHistoryDao
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.domain.model.SearchRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SearchHistoryRepositoryImplTest {
    private lateinit var db: AppDatabase
    private val clock = FakeClock()
    private val logger = RecordingLogger()
    private lateinit var repo: SearchHistoryRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDb()
        repo = SearchHistoryRepositoryImpl(db.searchHistoryDao(), clock, logger, maxEntries = 3)
    }

    @After
    fun tearDown() {
        if (db.isOpen) db.close()
    }

    private suspend fun recordAt(time: Long, text: String) {
        clock.time = time
        repo.record(text)
    }

    @Test
    fun record_searchingAgainMovesWordToTopWithoutDuplicates() = runTest {
        recordAt(1, "apple")
        recordAt(2, "banana")
        recordAt(3, " Apple ")

        assertEquals(
            listOf(SearchRecord("apple", 3), SearchRecord("banana", 2)),
            repo.recent().first(),
        )
    }

    @Test
    fun record_keepsOnlyNewestEntries() = runTest {
        recordAt(1, "a")
        recordAt(2, "b")
        recordAt(3, "c")
        recordAt(4, "d")

        assertEquals(listOf("d", "c", "b"), repo.recent(limit = 10).first().map { it.text })
    }

    @Test
    fun recent_respectsLimit() = runTest {
        recordAt(1, "a")
        recordAt(2, "b")

        assertEquals(listOf("b"), repo.recent(limit = 1).first().map { it.text })
    }

    @Test
    fun record_ignoresBlankText() = runTest {
        repo.record("   ")
        assertTrue(repo.recent().first().isEmpty())
    }

    @Test
    fun deleteAndClear() = runTest {
        recordAt(1, "a")
        recordAt(2, "b")

        repo.delete("A")
        assertEquals(listOf("b"), repo.recent().first().map { it.text })

        repo.clear()
        assertTrue(repo.recent().first().isEmpty())
    }

    @Test
    fun databaseErrors_areLoggedNotThrown() = runTest {
        val broken = object : SearchHistoryDao by db.searchHistoryDao() {
            override suspend fun record(entry: SearchHistoryEntity, keep: Int) = throw SQLiteException("disk full")
            override suspend fun delete(word: String) = throw SQLiteException("disk full")
            override suspend fun clear() = throw SQLiteException("disk full")
        }
        val repo = SearchHistoryRepositoryImpl(broken, clock, logger)

        repo.record("apple")
        repo.delete("apple")
        repo.clear()
        assertEquals(3, logger.errors.size)
    }
}
