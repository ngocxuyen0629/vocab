package com.uit.vocabbuilder.ui.search

import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.ui.FakeSearchHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows recent history and supports delete and clear`() = runTest(dispatcher) {
        val repo = FakeSearchHistoryRepository(
            listOf(SearchRecord("hello", 3), SearchRecord("world", 2), SearchRecord("cat", 1)),
        )
        val vm = SearchViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.history.collect {} }
        advanceUntilIdle()
        assertEquals(listOf("hello", "world", "cat"), vm.history.value.map { it.text })

        vm.delete("world")
        advanceUntilIdle()
        assertEquals(listOf("hello", "cat"), vm.history.value.map { it.text })

        // Tra lại một từ (do màn Chi tiết ghi) đưa nó lên đầu, không tạo dòng trùng.
        repo.record("Cat")
        advanceUntilIdle()
        assertEquals(listOf("cat", "hello"), vm.history.value.map { it.text })

        vm.clear()
        advanceUntilIdle()
        assertTrue(vm.history.value.isEmpty())
    }

    @Test
    fun `shows at most the history limit`() = runTest(dispatcher) {
        val records = (1..30).map { SearchRecord("w$it", it.toLong()) }
        val vm = SearchViewModel(FakeSearchHistoryRepository(records))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.history.collect {} }
        advanceUntilIdle()
        assertEquals(SearchViewModel.HISTORY_LIMIT, vm.history.value.size)
    }
}
