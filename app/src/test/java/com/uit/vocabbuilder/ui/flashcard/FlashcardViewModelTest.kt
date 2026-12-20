package com.uit.vocabbuilder.ui.flashcard

import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.FakeSavedWordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class FlashcardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val apple = Word("apple", null, "noun", "a fruit", null)
    private val cat = Word("cat", null, "noun", "an animal", null)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun FlashcardViewModel.studying() = state.value as FlashcardState.Studying

    @Test
    fun `empty notebook shows empty state`() = runTest(dispatcher) {
        val vm = FlashcardViewModel(FakeSavedWordRepository())
        advanceUntilIdle()
        assertEquals(FlashcardState.Empty(WordFilter.ALL), vm.state.value)
    }

    @Test
    fun `empty state reloads after words are saved`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository()
        val vm = FlashcardViewModel(repo)
        advanceUntilIdle()
        assertEquals(FlashcardState.Empty(WordFilter.ALL), vm.state.value)

        repo.words.value = listOf(apple)
        vm.refreshIfEmpty()
        advanceUntilIdle()
        assertEquals(listOf("apple"), vm.studying().cards.map { it.text })

        // Đang học thì không bị bắt đầu lại.
        vm.flip()
        vm.refreshIfEmpty()
        advanceUntilIdle()
        assertTrue(vm.studying().flipped)
    }

    @Test
    fun `cannot mark before flipping, flip shows back`() = runTest(dispatcher) {
        val vm = FlashcardViewModel(FakeSavedWordRepository(listOf(apple)))
        advanceUntilIdle()
        assertFalse(vm.studying().flipped)

        vm.flip()
        assertTrue(vm.studying().flipped)
    }

    @Test
    fun `marking saves status, moves on and finishes with a summary`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple, cat))
        val vm = FlashcardViewModel(repo)
        advanceUntilIdle()

        vm.flip()
        vm.mark(known = true)
        advanceUntilIdle()
        assertEquals(1, vm.studying().index)
        assertFalse("thẻ mới bắt đầu ở mặt trước", vm.studying().flipped)

        vm.flip()
        vm.mark(known = false)
        advanceUntilIdle()
        assertEquals(FlashcardState.Finished(known = 1, learning = 1), vm.state.value)
        assertTrue(repo.words.value.first { it.text == "apple" }.isKnown)
        assertFalse(repo.words.value.first { it.text == "cat" }.isKnown)
    }

    @Test
    fun `review learning starts a session with only learning words`() = runTest(dispatcher) {
        val vm = FlashcardViewModel(FakeSavedWordRepository(listOf(apple.copy(isKnown = true), cat)))
        advanceUntilIdle()

        vm.start(WordFilter.LEARNING)
        advanceUntilIdle()
        assertEquals(listOf("cat"), vm.studying().cards.map { it.text })
    }

    @Test
    fun `failed save is reported but the session continues`() = runTest(dispatcher) {
        val vm = FlashcardViewModel(FakeSavedWordRepository(listOf(apple), failWrites = true))
        advanceUntilIdle()

        vm.flip()
        vm.mark(known = true)
        advanceUntilIdle()
        assertTrue(vm.saveFailed.value)
        assertEquals(FlashcardState.Finished(known = 1, learning = 0), vm.state.value)

        vm.onSaveFailedShown()
        assertFalse(vm.saveFailed.value)
    }

    @Test
    fun `session starts with due words and marks them as scheduled`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple, cat))
        repo.dueTexts = setOf("cat")
        val vm = FlashcardViewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf("cat"), vm.studying().cards.map { it.text })
        assertTrue(vm.studying().scheduled)
    }

    @Test
    fun `nothing due falls back to extra practice over the whole notebook`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple, cat))
        repo.dueTexts = emptySet()
        val vm = FlashcardViewModel(repo)
        advanceUntilIdle()

        assertEquals(setOf("apple", "cat"), vm.studying().cards.map { it.text }.toSet())
        assertFalse(vm.studying().scheduled)
    }

    @Test
    fun `marking records a review for the card`() = runTest(dispatcher) {
        val repo = FakeSavedWordRepository(listOf(apple))
        val vm = FlashcardViewModel(repo)
        advanceUntilIdle()

        vm.flip()
        vm.mark(known = false)
        advanceUntilIdle()

        assertEquals(listOf("apple" to false), repo.reviews)
    }

    @Test
    fun `a saved review counts as studying today, a failed one does not`() = runTest(dispatcher) {
        var recorded = 0
        val streak = object : StudyStreak {
            override fun current() = 0
            override fun recordStudy() { recorded++ }
        }
        val ok = FlashcardViewModel(FakeSavedWordRepository(listOf(apple)), streak)
        advanceUntilIdle()
        ok.flip()
        ok.mark(known = true)
        advanceUntilIdle()
        assertEquals(1, recorded)

        val broken = FlashcardViewModel(FakeSavedWordRepository(listOf(apple), failWrites = true), streak)
        advanceUntilIdle()
        broken.flip()
        broken.mark(known = true)
        advanceUntilIdle()
        assertEquals(1, recorded)
    }
}
