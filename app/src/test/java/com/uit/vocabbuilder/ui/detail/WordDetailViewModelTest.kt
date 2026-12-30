package com.uit.vocabbuilder.ui.detail

import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.PhraseRepository
import com.uit.vocabbuilder.ui.FakeSavedWordRepository
import com.uit.vocabbuilder.ui.FakeSearchHistoryRepository
import com.uit.vocabbuilder.ui.FakeTranslationRepository
import com.uit.vocabbuilder.domain.model.TranslationResult
import kotlinx.coroutines.CompletableDeferred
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
    private val savedHello = Word("hello", "/həˈləʊ/", "noun", "a greeting", null)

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
        val vm = WordDetailViewModel("hello", FakeDictionary { gate.await() }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository())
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
        val vm = WordDetailViewModel("asdf", FakeDictionary { LookupResult.Failed(LookupError.NotFound) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository())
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
        val vm = WordDetailViewModel("hello", dictionary, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository())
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
        val saved = FakeSavedWordRepository()
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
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
        val saved = FakeSavedWordRepository(listOf(savedHello))
        val vm = WordDetailViewModel("Hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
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
        val saved = FakeSavedWordRepository(saveResult = SaveResult.Failed)
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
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
            FakeSavedWordRepository(listOf(savedHello)),
            FakeSearchHistoryRepository(),
            FakeTranslationRepository(),
        )
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
    }

    @Test
    fun `network error with unsaved word still shows error`() = runTest(dispatcher) {
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Failed(LookupError.Network) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.Network), vm.state.value.lookup)
    }

    @Test
    fun `not found is not replaced by local data`() = runTest(dispatcher) {
        val vm = WordDetailViewModel(
            "hello",
            FakeDictionary { LookupResult.Failed(LookupError.NotFound) },
            FakeSavedWordRepository(listOf(savedHello)),
            FakeSearchHistoryRepository(),
            FakeTranslationRepository(),
        )
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Error(LookupError.NotFound), vm.state.value.lookup)
    }

    @Test
    fun `toggle before lookup finishes does nothing`() = runTest(dispatcher) {
        val saved = FakeSavedWordRepository()
        val vm = WordDetailViewModel("hello", FakeDictionary { CompletableDeferred<LookupResult>().await() }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        vm.toggleSave()
        advanceUntilIdle()
        assertEquals(0, saved.saveCalls)
    }

    @Test
    fun `successful lookup is recorded in history with dictionary text`() = runTest(dispatcher) {
        val history = FakeSearchHistoryRepository()
        val vm = WordDetailViewModel("Hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), history, FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(listOf("hello"), history.recorded)
    }

    @Test
    fun `offline fallback to saved data is not recorded in history`() = runTest(dispatcher) {
        val history = FakeSearchHistoryRepository()
        val dictionary = FakeDictionary { LookupResult.Failed(LookupError.Network) }
        val vm = WordDetailViewModel("hello", dictionary, FakeSavedWordRepository(listOf(savedHello)), history, FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
        assertTrue(history.recorded.isEmpty())
    }

    @Test
    fun `failed lookup is not recorded in history`() = runTest(dispatcher) {
        val history = FakeSearchHistoryRepository()
        val dictionary = FakeDictionary { LookupResult.Failed(LookupError.Network) }
        val vm = WordDetailViewModel("hello", dictionary, FakeSavedWordRepository(), history, FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertTrue(history.recorded.isEmpty())
    }

    @Test
    fun `toggle favorite on saved word marks and unmarks it`() = runTest(dispatcher) {
        val saved = FakeSavedWordRepository(listOf(savedHello))
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertFalse(vm.state.value.isFavorite)

        vm.toggleFavorite()
        advanceUntilIdle()
        assertTrue(vm.state.value.isFavorite)
        assertTrue(saved.words.value.single().isFavorite)

        vm.toggleFavorite()
        advanceUntilIdle()
        assertFalse(vm.state.value.isFavorite)
    }

    @Test
    fun `toggle favorite on unsaved word does nothing`() = runTest(dispatcher) {
        val saved = FakeSavedWordRepository()
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()

        vm.toggleFavorite()
        advanceUntilIdle()
        assertFalse(vm.state.value.isFavorite)
        assertEquals(null, vm.state.value.message)
    }

    @Test
    fun `favorite failure is reported`() = runTest(dispatcher) {
        val saved = FakeSavedWordRepository(listOf(savedHello))
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        saved.failWrites = true

        vm.toggleFavorite()
        advanceUntilIdle()
        assertFalse(vm.state.value.isFavorite)
        assertEquals(DetailMessage.FavoriteFailed("hello"), vm.state.value.message)
    }

    @Test
    fun `removing a favorite word clears favorite state`() = runTest(dispatcher) {
        val saved = FakeSavedWordRepository(listOf(savedHello.copy(isFavorite = true)))
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, saved, FakeSearchHistoryRepository(), FakeTranslationRepository())
        subscribe(vm)
        advanceUntilIdle()
        assertTrue(vm.state.value.isFavorite)

        vm.toggleSave()
        advanceUntilIdle()
        assertFalse(vm.state.value.isSaved)
        assertFalse(vm.state.value.isFavorite)
    }

    @Test
    fun `found word is translated to vietnamese`() = runTest(dispatcher) {
        val translator = FakeTranslationRepository()
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), translator)
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(TranslationState.Found("xin chào"), vm.state.value.translation)
        assertEquals(listOf("hello"), translator.calls)
    }

    @Test
    fun `translation is loading without blocking the english meaning`() = runTest(dispatcher) {
        val gate = CompletableDeferred<TranslationResult>()
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository { gate.await() })
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
        assertEquals(TranslationState.Loading, vm.state.value.translation)
        gate.complete(TranslationResult.Found("xin chào"))
        advanceUntilIdle()
        assertEquals(TranslationState.Found("xin chào"), vm.state.value.translation)
    }

    @Test
    fun `failed translation keeps the lookup and can be retried`() = runTest(dispatcher) {
        var ok = false
        val translator = FakeTranslationRepository { if (ok) TranslationResult.Found("xin chào") else TranslationResult.Unavailable }
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), translator)
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(LookupState.Success(hello), vm.state.value.lookup)
        assertEquals(TranslationState.Unavailable, vm.state.value.translation)

        ok = true
        vm.retryTranslation()
        advanceUntilIdle()
        assertEquals(TranslationState.Found("xin chào"), vm.state.value.translation)
    }

    @Test
    fun `word without a reliable translation hides the line and does not offer a retry`() = runTest(dispatcher) {
        val vm = WordDetailViewModel("radio", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository { TranslationResult.NoTranslation })
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(TranslationState.None, vm.state.value.translation)
    }

    @Test
    fun `lookup error does not request a translation`() = runTest(dispatcher) {
        val translator = FakeTranslationRepository()
        val vm = WordDetailViewModel("asdf", FakeDictionary { LookupResult.Failed(LookupError.NotFound) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), translator)
        subscribe(vm)
        advanceUntilIdle()
        assertTrue(translator.calls.isEmpty())
        vm.retryTranslation()
        advanceUntilIdle()
        assertTrue(translator.calls.isEmpty())
    }

    @Test
    fun `phrases appear with their vietnamese meaning`() = runTest(dispatcher) {
        val phrases = object : PhraseRepository {
            override suspend fun phrases(word: String, partsOfSpeech: Set<String>) = listOf("$word there")
        }
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), FakeTranslationRepository(), phrases)
        subscribe(vm)
        advanceUntilIdle()
        assertEquals(listOf(Phrase("hello there", "xin chào")), vm.state.value.phrases)
    }

    @Test
    fun `examples are translated once and failure can be retried`() = runTest(dispatcher) {
        var online = false
        val translator = FakeTranslationRepository(
            sentence = { if (online) TranslationResult.Found("vi $it") else TranslationResult.Unavailable },
        )
        val vm = WordDetailViewModel("hello", FakeDictionary { LookupResult.Found(hello) }, FakeSavedWordRepository(), FakeSearchHistoryRepository(), translator)
        subscribe(vm)
        vm.translateExamples(listOf("a", "b"))
        advanceUntilIdle()
        assertTrue(vm.state.value.examplesFailed)
        // Đang lỗi thì không gọi tiếp.
        assertEquals(listOf("a"), translator.sentences)

        online = true
        vm.retryExamples()
        advanceUntilIdle()
        vm.translateExamples(listOf("a", "b"))
        advanceUntilIdle()
        assertFalse(vm.state.value.examplesFailed)
        assertEquals(mapOf("a" to "vi a", "b" to "vi b"), vm.state.value.examples)
        assertEquals(listOf("a", "a", "b"), translator.sentences)
    }
}

private class FakeDictionary(private val block: suspend (String) -> LookupResult) : DictionaryRepository {
    override suspend fun lookup(word: String) = block(word)
}
