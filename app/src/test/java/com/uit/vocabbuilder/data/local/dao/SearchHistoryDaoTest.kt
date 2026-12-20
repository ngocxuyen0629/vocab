package com.uit.vocabbuilder.data.local.dao

import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Truy vấn của bảng `search_history` (issue #20). */
@RunWith(RobolectricTestRunner::class)
class SearchHistoryDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: SearchHistoryDao

    @Before
    fun setUp() {
        db = inMemoryDb()
        dao = db.searchHistoryDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun words(limit: Int = 10) = dao.observeRecent(limit).first().map { it.word }

    @Test
    fun upsert_sameWord_updatesTimeInsteadOfAddingRow() = runTest {
        dao.upsert(SearchHistoryEntity("apple", 1))
        dao.upsert(SearchHistoryEntity("cat", 2))
        dao.upsert(SearchHistoryEntity("apple", 3))

        assertEquals(
            listOf(SearchHistoryEntity("apple", 3), SearchHistoryEntity("cat", 2)),
            dao.observeRecent(10).first(),
        )
    }

    @Test
    fun observeRecent_isNewestFirstAndLimited() = runTest {
        dao.upsert(SearchHistoryEntity("mid", 20))
        dao.upsert(SearchHistoryEntity("new", 30))
        dao.upsert(SearchHistoryEntity("old", 10))

        assertEquals(listOf("new", "mid"), words(limit = 2))
    }

    @Test
    fun trimTo_removesOnlyOldestRows() = runTest {
        (1L..5L).forEach { dao.upsert(SearchHistoryEntity("w$it", it)) }

        dao.trimTo(10)
        assertEquals(5, words().size)

        dao.trimTo(2)
        assertEquals(listOf("w5", "w4"), words())
    }

    @Test
    fun record_existingWordAtLimit_doesNotDropOthers() = runTest {
        dao.record(SearchHistoryEntity("apple", 1), keep = 2)
        dao.record(SearchHistoryEntity("cat", 2), keep = 2)
        dao.record(SearchHistoryEntity("apple", 3), keep = 2)
        assertEquals(listOf("apple", "cat"), words())

        dao.record(SearchHistoryEntity("dog", 4), keep = 2)
        assertEquals(listOf("dog", "apple"), words())
    }

    @Test
    fun deleteAndClear() = runTest {
        listOf("a", "b", "c").forEachIndexed { i, word -> dao.upsert(SearchHistoryEntity(word, i.toLong())) }

        dao.delete("b")
        assertEquals(listOf("c", "a"), words())

        dao.clear()
        assertTrue(words().isEmpty())
    }
}
