package com.uit.vocabbuilder.ui.saved.demo

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadResult
import androidx.paging.testing.TestPager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlowDemoPagingSourceTest {
    private val pageSize = 20
    private val onePageFirst = PagingConfig(pageSize = pageSize, initialLoadSize = pageSize, enablePlaceholders = false)

    @Test
    fun largerInitialLoad_doesNotRepeatRows() = runTest {
        // Mặc định initialLoadSize = 3 × pageSize: trang sau vẫn phải nối tiếp, không trùng id.
        val pager = TestPager(PagingConfig(pageSize = pageSize), SlowDemoPagingSource(pageSize, failAtPage = 0))

        val first = pager.refresh() as LoadResult.Page
        val next = pager.append() as LoadResult.Page

        assertEquals(60, first.data.size)
        assertEquals("word61", next.data.first().word)
        val ids = pager.getPages().flatMap { it.data }.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun page3_failsOnce_thenRetrySucceeds() = runTest {
        val pager = TestPager(onePageFirst, SlowDemoPagingSource(pageSize))
        pager.refresh()
        pager.append()

        val failed = pager.append()
        val retried = pager.append() as LoadResult.Page

        assertTrue(failed is LoadResult.Error)
        assertEquals("word41", retried.data.first().word)
        assertEquals(60, pager.getPages().sumOf { it.data.size })
    }

    @Test
    fun defaultInitialLoad_stillFailsOnFirstAppendPastPage3() = runTest {
        // initialLoadSize mặc định = 60: lần append đầu bắt đầu ở offset 60, đã qua trang 3 nên phải lỗi.
        val pager = TestPager(PagingConfig(pageSize = pageSize), SlowDemoPagingSource(pageSize))
        pager.refresh()

        assertTrue(pager.append() is LoadResult.Error)
        assertEquals("word61", (pager.append() as LoadResult.Page).data.first().word)
    }

    @Test
    fun newInstance_failsAgain_forNextRehearsal() = runTest {
        repeat(2) {
            val pager = TestPager(onePageFirst, SlowDemoPagingSource(pageSize))
            pager.refresh()
            pager.append()
            assertTrue(pager.append() is LoadResult.Error)
        }
    }

    @Test
    fun lastPage_hasNoNextKey() = runTest {
        val pager = TestPager(onePageFirst, SlowDemoPagingSource(pageSize, total = 45, failAtPage = 0))
        pager.refresh()
        pager.append()

        val last = pager.append() as LoadResult.Page

        assertEquals(5, last.data.size)
        assertNull(last.nextKey)
    }

    @Test
    fun fakeIds_neverClashWithRoomIds() = runTest {
        val page = TestPager(onePageFirst, SlowDemoPagingSource(pageSize)).refresh() as LoadResult.Page
        assertTrue(page.data.all { it.id < 0 })
    }
}
