package com.uit.vocabbuilder.ui.quiz

import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordQuizStats
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.ui.FakeSavedWordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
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

internal class FakeQuizRepository(var fail: Boolean = false) : QuizRepository {
    val saved = mutableListOf<Pair<Long, List<QuizAnswerInput>>>()

    override suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>): SaveQuizResult {
        if (fail || answers.isEmpty()) return SaveQuizResult.Failed
        saved += startedAt to answers
        return SaveQuizResult.Saved(saved.size.toLong())
    }

    override val sessions: Flow<List<QuizSession>> = flowOf(emptyList())
    override fun sessionDetail(sessionId: Long): Flow<QuizSessionDetail?> = flowOf(null)
    override suspend fun clearHistory() = Unit
    override val stats: Flow<QuizStats> = flowOf(QuizStats())
    override fun weakWords(limit: Int): Flow<List<WordQuizStats>> = flowOf(emptyList())
}

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val apple = Word("apple", null, "noun", "a fruit", null)
    private val cat = Word("cat", null, "noun", "an animal", null)
    private val dog = Word("dog", null, "noun", "an animal", null)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(words: List<Word>, quiz: QuizRepository = FakeQuizRepository()) =
        QuizViewModel(FakeSavedWordRepository(words), quiz, now = { 1_000L })

    private fun QuizViewModel.playing() = state.value as QuizState.Playing

    @Test
    fun `fewer than two words is not enough`() = runTest(dispatcher) {
        val vm = vm(listOf(apple))
        advanceUntilIdle()
        assertEquals(QuizState.NotEnough(1), vm.state.value)
    }

    @Test
    fun `every question has the correct answer once and distinct options`() = runTest(dispatcher) {
        val vm = vm(listOf(apple, cat, dog))
        advanceUntilIdle()
        vm.playing().questions.forEach { q ->
            assertEquals(1, q.options.count { it == q.correct })
            assertEquals(q.options.size, q.options.toSet().size)
            assertTrue(q.options.size >= 2)
        }
    }

    @Test
    fun `question without any wrong option is skipped`() = runTest(dispatcher) {
        // cat và dog cùng nghĩa: chỉ còn nhau làm đáp án sai thì không có -> bỏ cả hai câu.
        val vm = vm(listOf(cat, dog))
        advanceUntilIdle()
        assertEquals(QuizState.NotEnough(2), vm.state.value)
    }

    @Test
    fun `pick locks the question, finishing saves the session and shows score`() = runTest(dispatcher) {
        val quiz = FakeQuizRepository()
        val vm = vm(listOf(apple, cat), quiz)
        advanceUntilIdle()

        val first = vm.playing().question
        vm.pick(first.correct)
        vm.pick(first.options.first { it != first.correct }) // lần chọn thứ hai bị bỏ qua
        assertEquals(first.correct, vm.playing().picked)
        vm.next()

        val second = vm.playing().question
        assertNull(vm.playing().picked)
        val wrong = second.options.first { it != second.correct }
        vm.pick(wrong)
        vm.next()
        advanceUntilIdle()

        val result = vm.state.value as QuizState.Finished
        assertEquals(1, result.correct)
        assertEquals(2, result.total)
        assertEquals(listOf(QuizAnswerInput(second.word, wrong, second.correct)), result.wrong)
        assertTrue(result.saved)
        assertEquals(1_000L, quiz.saved.single().first)
        assertEquals(2, quiz.saved.single().second.size)
    }

    @Test
    fun `not enough reloads after more words are saved`() = runTest(dispatcher) {
        val words = FakeSavedWordRepository(listOf(apple))
        val vm = QuizViewModel(words, FakeQuizRepository(), now = { 1_000L })
        advanceUntilIdle()
        assertEquals(QuizState.NotEnough(1), vm.state.value)

        words.words.value = listOf(apple, cat)
        vm.refreshIfNotEnough()
        advanceUntilIdle()
        assertTrue(vm.state.value is QuizState.Playing)
    }

    @Test
    fun `next does nothing before picking`() = runTest(dispatcher) {
        val vm = vm(listOf(apple, cat))
        advanceUntilIdle()
        vm.next()
        assertEquals(0, vm.playing().index)
    }

    @Test
    fun `save failure still shows the result`() = runTest(dispatcher) {
        val vm = vm(listOf(apple, cat), FakeQuizRepository(fail = true))
        advanceUntilIdle()
        repeat(vm.playing().questions.size) {
            vm.pick(vm.playing().question.correct)
            vm.next()
        }
        advanceUntilIdle()
        val result = vm.state.value as QuizState.Finished
        assertFalse(result.saved)
        assertEquals(result.total, result.correct)
    }
}
