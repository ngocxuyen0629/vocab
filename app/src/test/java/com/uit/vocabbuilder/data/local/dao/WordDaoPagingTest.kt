package com.uit.vocabbuilder.data.local.dao

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.local.DemoSeed
import com.uit.vocabbuilder.data.local.database.AppDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** PagingSource của saved_words chỉ đọc từng trang, không đọc cả bảng. */
@RunWith(RobolectricTestRunner::class)
class WordDaoPagingTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: WordDao
    private val config = PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false)

    @Before
    fun setUp() {
        // Executor đồng bộ: observer mà PagingSource của Room đăng ký chạy ngay trên luồng test,
        // không còn việc nào chạy nền sau khi db.close() (gây lỗi lan sang test khác).
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        dao = db.wordDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun refresh_loadsOnlyFirstPage_newestFirst() = runTest {
        DemoSeed.seed(dao, now = 10_000_000L)
        val pager = TestPager(config, dao.pagingSource())

        val page = pager.refresh() as PagingSource.LoadResult.Page

        assertEquals(20, page.data.size)
        assertEquals("word1", page.data.first().word)
        assertEquals("word20", page.data.last().word)
    }

    @Test
    fun append_loadsNextPage() = runTest {
        DemoSeed.seed(dao, now = 10_000_000L)
        val pager = TestPager(config, dao.pagingSource())
        pager.refresh()

        val next = pager.append() as PagingSource.LoadResult.Page

        assertEquals("word21", next.data.first().word)
        assertEquals(40, pager.getPages().sumOf { it.data.size })
    }

    @Test
    fun seed_isIdempotent() = runTest {
        DemoSeed.seed(dao, count = 50)
        DemoSeed.seed(dao, count = 50)

        val all = TestPager(PagingConfig(pageSize = 100), dao.pagingSource()).refresh()
            as PagingSource.LoadResult.Page
        assertEquals(50, all.data.size)
    }

    @Test
    fun searchPagingSource_matchesPartOfWord() = runTest {
        DemoSeed.seed(dao, count = 120)
        val page = TestPager(PagingConfig(pageSize = 100), dao.searchPagingSource("word11")).refresh()
            as PagingSource.LoadResult.Page

        // word11, word110..word119
        assertEquals(11, page.data.size)
    }
}
