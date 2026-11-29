package com.uit.vocabbuilder.ui.detail

import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WordDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val hello = WordDetail(
        text = "hello",
        phonetic = "/həˈləʊ/",
        meanings = listOf(Meaning("noun", listOf(Definition("a greeting", null)))),
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Giữ state "nóng" như khi màn hình đang hiển thị (state dùng WhileSubscribed). */
    private fun TestScope.subscribe(vm: WordDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
    }

    @Test
    fun `shows loading then success`() = runTest(dispatcher) {
        val gate = CompletableDeferred<LookupResult>()
        val vm = WordDetailViewModel("hello", FakeDictionary { gate.await() }, FakeSaved())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Loading, vm.state.value.lookup)

        gate.complete(LookupResult.Found(hello))
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
        assertFalse(vm.state.value.isSaved)
    }

    @Test
    fun `not found maps to error state`() = runTest(dispatcher) {
        val vm = WordDetailViewModel("asdf", FakeDictionary { LookupResult.Failed(LookupError.NotFound) }, FakeSaved())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.NotFound), vm.state.value.lookup)
    }

    @Test
    fun `retry after network error loads again`() = runTest(dispatcher) {
        var calls = 0
        val dictionary = FakeDictionary {
            calls++
            if (calls == 1) LookupResult.Failed(LookupError.Network) else LookupResult.Found(hello)
        }
        val vm = WordDetailViewModel("hello", dictionary, FakeSaved())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.Network), vm.state.value.lookup)

        vm.retry()
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
        assertEquals(2, calls)
    }

    @Test
    fun `toggle saves word and reports message`() = runTest(dispatcher) {
        val saved = FakeSaved()
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved)
        subscribe(vm)
        advanceUntilIdle()

        vm.toggleSave()
        advanceUntilIdle()
        assertTrue(vm.state.value.isSaved)
        assertEquals(DetailMessage.Saved("hello"), vm.state.value.message)
        assertFalse(vm.state.value.saving)

        vm.onMessageShown()
        advanceUntilIdle()
        assertEquals(null, vm.state.value.message)
    }

    @Test
    fun `toggle on saved word removes it`() = runTest(dispatcher) {
        val saved = FakeSaved(initial = setOf("hello"))
        val vm = WordDetailViewModel("Hello", FakeDictionary { LookupResult.Found(hello) }, saved)
        subscribe(vm)
        advanceUntilIdle()
        assertTrue(vm.state.value.isSaved)

        vm.toggleSave()
        advanceUntilIdle()
        assertFalse(vm.state.value.isSaved)
        assertEquals(DetailMessage.Removed("hello"), vm.state.value.message)
    }

    @Test
    fun `save failure is reported`() = runTest(dispatcher) {
        val saved = FakeSaved(saveResult = SaveResult.Failed)
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved)
        subscribe(vm)
        advanceUntilIdle()

        vm.toggleSave()
        advanceUntilIdle()
        assertFalse(vm.state.value.isSaved)
        assertEquals(DetailMessage.SaveFailed("hello"), vm.state.value.message)
    }

    @Test
    fun `network error shows saved word from local data`() = runTest(dispatcher) {
        val vm = WordDetailViewModel(
            "hello",
            FakeDictionary { LookupResult.Failed(LookupError.Network) },
            FakeSaved(initial = setOf("hello"), local = mapOf("hello" to hello)),
        )
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
    }

    @Test
    fun `network error with unsaved word still shows error`() = runTest(dispatcher) {
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Failed(LookupError.Network) }, FakeSaved())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.Network), vm.state.value.lookup)
    }

    @Test
    fun `not found is not replaced by local data`() = runTest(dispatcher) {
        val vm = WordDetailViewModel(
            "hello",
            FakeDictionary { LookupResult.Failed(LookupError.NotFound) },
            FakeSaved(initial = setOf("hello"), local = mapOf("hello" to hello)),
        )
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.NotFound), vm.state.value.lookup)
    }

    @Test
    fun `toggle before lookup finishes does nothing`() = runTest(dispatcher) {
        val saved = FakeSaved()
        val vm = WordDetailViewModel("hello", FakeDictionary { CompletableDeferred<LookupResult>().await() }, saved)
        subscribe(vm)
        vm.toggleSave()
        advanceUntilIdle()
        assertEquals(0, saved.saveCalls)
    }
}

private class FakeDictionary(private val block: suspend (String) -> LookupResult) : DictionaryRepository {
    override suspend fun lookup(word: String) = block(word)
}

private class FakeSaved(
    initial: Set<String> = emptySet(),
    private val saveResult: SaveResult = SaveResult.Saved,
    private val local: Map<String, WordDetail> = emptyMap(),
) : SavedWordRepository {
    private val keys = MutableStateFlow(initial)
    var saveCalls = 0

    override val savedWords: Flow<List<Word>> =
        keys.map { set -> set.map { Word(it, null, null, "", null) } }

    override fun isSaved(text: String) = keys.map { text.trim().lowercase() in it }

    override suspend fun findSaved(text: String): WordDetail? = local[text.trim().lowercase()]

    override suspend fun save(detail: WordDetail): SaveResult {
        saveCalls++
        if (saveResult == SaveResult.Saved) keys.value += detail.text.trim().lowercase()
        return saveResult
    }

    override suspend fun delete(text: String): Boolean {
        val key = text.trim().lowercase()
        val existed = key in keys.value
        keys.value -= key
        return existed
    }

    override val favoriteWords: Flow<List<Word>> = flowOf(emptyList())

    override suspend fun setFavorite(text: String, favorite: Boolean) = false
}
