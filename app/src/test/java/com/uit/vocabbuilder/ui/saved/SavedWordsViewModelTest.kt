package com.uit.vocabbuilder.ui.saved

import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.ui.FakeDeckRepository
import com.uit.vocabbuilder.ui.FakeSavedWordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SavedWordsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val apple = Word("apple", null, "noun", "a fruit", null)
    private val pineapple = Word("pineapple", null, "noun", "a tropical fruit", null, isKnown = true)
    private val cat = Word("cat", null, "noun", "an animal", "the cat sat", isFavorite = true)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.subscribe(vm: SavedWordsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
    }

    private fun SavedWordsViewModel.words() = (state.value.list as SavedListState.Content).words.map { it.text }

    @Test
    fun `starts loading then shows all words with counts`() = runTest(dispatcher) {
        val vm = SavedWordsViewModel(FakeSavedWordRepository(listOf(apple, pineapple, cat)), FakeDeckRepository())
        assertEquals(SavedListState.Loading, vm.state.value.list)

        subscribe(vm)
        advanceUntilIdle()
        assertEquals(listOf("apple", "pineapple", "cat"), vm.words())
        assertEquals(WordCounts(total = 3, known = 1, favorite = 1), vm.state.value.counts)
    }

    @Test
    fun `empty notebook shows no words state`() = runTest(dispatcher) {
        val vm = SavedWordsViewModel(FakeSavedWordRepository(), FakeDeckRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(SavedListState.NoWords, vm.state.value.list)

        // Kể cả khi đang lọc: sổ trống thì gợi ý đi lưu từ, không phải "xóa bộ lọc".
        vm.onFilterChange(WordFilter.FAVORITE)
        advanceUntilIdle()
        assertEquals(SavedListState.NoWords, vm.state.value.list)
    }

    @Test
    fun `query and filter narrow the list and are passed to the repository`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple, pineapple, cat))
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)

        vm.onQueryChange("apple")
        advanceUntilIdle()
        assertEquals(listOf("apple", "pineapple"), vm.words())

        vm.onFilterChange(WordFilter.LEARNING)
        advanceUntilIdle()
        assertEquals(listOf("apple"), vm.words())
        assertEquals("apple" to WordFilter.LEARNING, repo.searches.last())

        vm.onFilterChange(WordFilter.FAVORITE)
        advanceUntilIdle()
        assertEquals(SavedListState.NoMatches, vm.state.value.list)

        vm.clearFilters()
        advanceUntilIdle()
        assertEquals("", vm.query.value)
        assertEquals(WordFilter.ALL, vm.state.value.filter)
        assertEquals(3, vm.words().size)
    }

    @Test
    fun `toggles favorite and known status`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple))
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)
        advanceUntilIdle()

        vm.toggleFavorite(apple)
        vm.toggleKnown(apple)
        advanceUntilIdle()
        val updated = repo.words.value.single()
        assertTrue(updated.isFavorite)
        assertTrue(updated.isKnown)
        assertEquals(WordCounts(total = 1, known = 1, favorite = 1), vm.state.value.counts)

        vm.toggleKnown(updated)
        advanceUntilIdle()
        assertFalse(repo.words.value.single().isKnown)
        assertNull(vm.state.value.message)
    }

    @Test
    fun `known change that leaves the filter is reported and can be undone`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple, pineapple))
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)
        vm.onFilterChange(WordFilter.LEARNING)
        advanceUntilIdle()
        assertEquals(listOf("apple"), vm.words())

        vm.toggleKnown(apple)
        advanceUntilIdle()
        val change = SavedMessage.KnownChanged("apple", known = true)
        assertEquals(change, vm.state.value.message)
        assertEquals(SavedListState.NoMatches, vm.state.value.list)

        vm.onMessageShown(change)
        vm.undoKnown(change)
        advanceUntilIdle()
        assertFalse(repo.words.value.first { it.text == "apple" }.isKnown)
        assertEquals(listOf("apple"), vm.words())
        assertNull(vm.state.value.message)
    }

    @Test
    fun `undo decision uses the filter at click time`() = runTest(dispatcher) {
        val vm = SavedWordsViewModel(FakeSavedWordRepository(listOf(apple)), FakeDeckRepository())
        subscribe(vm)
        vm.onFilterChange(WordFilter.LEARNING)
        advanceUntilIdle()

        // Đổi bộ lọc trước khi lần ghi kịp chạy: vẫn báo theo bộ lọc lúc bấm.
        vm.toggleKnown(apple)
        vm.onFilterChange(WordFilter.ALL)
        advanceUntilIdle()
        assertEquals(SavedMessage.KnownChanged("apple", known = true), vm.state.value.message)
    }

    @Test
    fun `clearing an old message keeps a newer one`() = runTest(dispatcher) {
        val vm = SavedWordsViewModel(FakeSavedWordRepository(listOf(apple, pineapple)), FakeDeckRepository())
        subscribe(vm)
        vm.onFilterChange(WordFilter.LEARNING)
        advanceUntilIdle()

        vm.delete(pineapple)
        advanceUntilIdle()
        val old = vm.state.value.message!!
        vm.toggleKnown(apple)
        advanceUntilIdle()
        val newer = SavedMessage.KnownChanged("apple", known = true)

        // Effect của tin cũ bị hủy rồi mới chạy finally: không được xóa tin Hoàn tác mới.
        vm.onMessageShown(old)
        advanceUntilIdle()
        assertEquals(newer, vm.state.value.message)
    }

    @Test
    fun `failed status change is reported`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple), failWrites = true)
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)
        advanceUntilIdle()

        vm.toggleFavorite(apple)
        advanceUntilIdle()
        assertEquals(SavedMessage.ChangeFailed("apple"), vm.state.value.message)

        vm.onMessageShown(SavedMessage.ChangeFailed("apple"))
        advanceUntilIdle()
        assertNull(vm.state.value.message)
    }

    @Test
    fun `update edits definition and reports result`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple))
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)
        advanceUntilIdle()

        vm.update(apple, "a red fruit", "an apple a day")
        advanceUntilIdle()
        assertEquals("a red fruit", repo.words.value.single().definition)
        assertEquals("an apple a day", repo.words.value.single().example)
        assertEquals(SavedMessage.Updated("apple"), vm.state.value.message)

        vm.update(apple, "   ", "")
        advanceUntilIdle()
        assertEquals("a red fruit", repo.words.value.single().definition)
        assertEquals(SavedMessage.UpdateFailed("apple"), vm.state.value.message)
    }

    @Test
    fun `delete removes word and last delete shows empty state`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple))
        val vm = SavedWordsViewModel(repo, FakeDeckRepository())
        subscribe(vm)
        advanceUntilIdle()

        vm.delete(apple)
        advanceUntilIdle()
        assertEquals(SavedMessage.Deleted("apple"), vm.state.value.message)
        assertEquals(SavedListState.NoWords, vm.state.value.list)

        vm.delete(apple)
        advanceUntilIdle()
        assertEquals(SavedMessage.DeleteFailed("apple"), vm.state.value.message)
    }

    @Test
    fun `choosing a deck filters the list and the chip counts but not the notebook total`() = runTest(dispatcher) {
        val words = FakeSavedWordRepository(listOf(apple, pineapple, cat)).apply { deckTexts = mapOf(1L to setOf(cat.text)) }
        val decks = FakeDeckRepository(listOf(Deck(1, "IELTS", 1)))
        val vm = SavedWordsViewModel(words, decks)
        subscribe(vm)
        vm.setDecks(cat.text, setOf(1))
        vm.onDeckChange(1)
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals(SavedListState.Content(listOf(cat)), s.list)
        assertEquals(3, s.counts.total)
        assertEquals(1, s.filterCounts.total)
        assertEquals(listOf("IELTS"), s.decksOf(cat).map { it.name })

        // Xóa bộ đang chọn thì quay về mọi bộ.
        vm.deleteDeck(1)
        advanceUntilIdle()
        assertEquals(null, vm.state.value.deckId)
        assertEquals(3, vm.state.value.filterCounts.total)
    }

    @Test
    fun `failing to assign decks shows a message`() = runTest(dispatcher) {
        val vm = SavedWordsViewModel(FakeSavedWordRepository(listOf(apple)), FakeDeckRepository(failWrites = true))
        subscribe(vm)
        vm.setDecks(apple.text, setOf(1))
        advanceUntilIdle()
        assertEquals(SavedMessage.ChangeFailed(apple.text), vm.state.value.message)
    }
}
