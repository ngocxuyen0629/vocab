package com.uit.vocabbuilder.ui.search

import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.domain.study.WordOfDay
import com.uit.vocabbuilder.ui.FakeSearchHistoryRepository
import com.uit.vocabbuilder.ui.FakeSuggestionRepository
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
        val vm = SearchViewModel(repo, FakeSuggestionRepository())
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
        val vm = SearchViewModel(FakeSearchHistoryRepository(records), FakeSuggestionRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.history.collect {} }
        advanceUntilIdle()
        assertEquals(SearchViewModel.HISTORY_LIMIT, vm.history.value.size)
    }

    @Test
    fun `suggestions follow the typed text after the debounce and keep only the latest query`() = runTest(dispatcher) {
        val suggestions = FakeSuggestionRepository(mapOf("hel" to listOf("help", "hello"), "hell" to listOf("hello")))
        val vm = SearchViewModel(FakeSearchHistoryRepository(), suggestions)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.suggestions.collect {} }
        advanceUntilIdle()
        assertEquals(emptyList<String>(), vm.suggestions.value)

        vm.onQueryChange("hel")
        vm.onQueryChange("hell ")
        advanceUntilIdle()
        // "hel" bị bỏ qua vì gõ tiếp trước khi hết debounce; khoảng trắng cuối được cắt.
        assertEquals(listOf("hell"), suggestions.requested.filter { it.isNotEmpty() })
        assertEquals(listOf("hello"), vm.suggestions.value)

        vm.onQueryChange("")
        advanceUntilIdle()
        assertEquals(emptyList<String>(), vm.suggestions.value)
    }

    @Test
    fun `highlights show the word of the day and the study streak`() = runTest(dispatcher) {
        var today = 20_000L * 24 * 60 * 60 * 1000
        var days = 3
        val streak = object : StudyStreak {
            override fun current() = days
            override fun recordStudy() = Unit
        }
        val vm = SearchViewModel(FakeSearchHistoryRepository(), FakeSuggestionRepository(), streak) { today }
        val first = vm.highlights.value
        assertEquals(3, first.streakDays)
        assertTrue(first.wordOfDay in WordOfDay.WORDS)

        today += 24 * 60 * 60 * 1000
        days = 4
        assertEquals("không tự đổi cho tới khi refresh", first, vm.highlights.value)
        vm.refresh()
        assertEquals(4, vm.highlights.value.streakDays)
        assertTrue(vm.highlights.value.wordOfDay != first.wordOfDay)
    }
}
