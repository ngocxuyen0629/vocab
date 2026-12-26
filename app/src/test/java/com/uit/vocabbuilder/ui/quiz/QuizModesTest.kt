package com.uit.vocabbuilder.ui.quiz

import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.Word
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizModesTest {
    private val dispatcher = StandardTestDispatcher()
    private val quiz = FakeQuizRepository()
    private var studied = 0
    private val streak = object : StudyStreak {
        override fun current() = 0
        override fun recordStudy() {
            studied++
        }
    }
    private val apple = Word("apple", null, "noun", "a fruit", "An Apple a day.")
    private val cat = Word("cat", null, "noun", "an animal", "Two cats sleep.")
    private val dog = Word("dog", null, "noun", "an animal", null)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun typing(mode: QuizMode, vararg words: Word) =
        TypingQuizViewModel(mode, FakeSavedWordRepository(words.toList()), quiz, streak, now = { 1_000L })

    private fun matching(vararg words: Word) =
        MatchingQuizViewModel(FakeSavedWordRepository(words.toList()), quiz, streak, now = { 1_000L })

    private fun TypingQuizViewModel.playing() = state.value as TypingQuizState.Playing
    private fun MatchingQuizViewModel.playing() = state.value as MatchingQuizState.Playing

    // ---- Che từ / chuẩn hóa ----

    @Test
    fun `mask hides only the whole word in any case`() {
        assertEquals("An _____ a day, _____!", TypedAnswer.mask("An Apple a day, apple!", "apple"))
        assertNull(TypedAnswer.mask("Two cats sleep.", "cat"))
        assertEquals("Please _____ now.", TypedAnswer.mask("Please give  up now.", "give up"))
        assertEquals("I _____ go.", TypedAnswer.mask("I don’t go.", "don't"))
        assertEquals("A _____ plan.", TypedAnswer.mask("A well-known plan.", "well-known"))
    }

    // ---- Điền từ ----

    @Test
    fun `fill in the blank only uses words whose example contains them`() = runTest(dispatcher) {
        val vm = typing(QuizMode.FILL_BLANK, apple, cat, dog)
        advanceUntilIdle()
        assertEquals(listOf(TypingQuestion("apple", "An _____ a day.", "a fruit")), vm.playing().questions)
    }

    @Test
    fun `fill in the blank without usable examples is not enough`() = runTest(dispatcher) {
        val vm = typing(QuizMode.FILL_BLANK, cat, dog)
        advanceUntilIdle()
        assertEquals(TypingQuizState.NotEnough, vm.state.value)
    }

    // ---- Nghe rồi gõ (chấm điểm chung cho hai chế độ gõ) ----

    @Test
    fun `typed answers ignore case and spaces, and are saved with the streak`() = runTest(dispatcher) {
        val vm = typing(QuizMode.LISTENING, apple, cat, dog)
        advanceUntilIdle()
        vm.submit("  APPLE ")
        assertTrue(vm.playing().isCorrect)
        vm.submit("other") // câu đã chấm thì không đổi được nữa
        assertTrue(vm.playing().isCorrect)
        vm.next()
        vm.submit("kat")
        assertFalse(vm.playing().isCorrect)
        vm.next()
        vm.skip()
        vm.next()
        advanceUntilIdle()

        val result = (vm.state.value as TypingQuizState.Done).result
        assertEquals(1 to 3, result.correct to result.total)
        val (startedAt, answers) = quiz.saved.single()
        assertEquals(1_000L, startedAt)
        assertEquals(
            listOf(
                QuizAnswerInput("apple", "apple", "apple"),
                QuizAnswerInput("cat", "kat", "cat"),
                QuizAnswerInput("dog", TypedAnswer.SKIPPED, "dog"),
            ),
            answers,
        )
        assertEquals(1, studied)
    }

    @Test
    fun `blank input is ignored and next waits for an answer`() = runTest(dispatcher) {
        val vm = typing(QuizMode.LISTENING, apple, cat)
        advanceUntilIdle()
        vm.submit("   ")
        vm.next()
        assertNull(vm.playing().answer)
        assertEquals(0, vm.playing().index)
    }

    @Test
    fun `listening needs at least one word`() = runTest(dispatcher) {
        val vm = typing(QuizMode.LISTENING)
        advanceUntilIdle()
        assertEquals(TypingQuizState.NotEnough, vm.state.value)
    }

    // ---- Nối từ ----

    @Test
    fun `matching needs two different meanings`() = runTest(dispatcher) {
        val vm = matching(cat, dog)
        advanceUntilIdle()
        assertEquals(MatchingQuizState.NotEnough, vm.state.value)
    }

    @Test
    fun `only the first try of each word is scored`() = runTest(dispatcher) {
        val vm = matching(apple, cat)
        advanceUntilIdle()
        vm.selectDefinition("a fruit") // chưa chọn từ
        assertTrue(vm.playing().answers.isEmpty())

        vm.selectWord("apple")
        vm.selectDefinition("an animal")
        assertEquals("an animal", vm.playing().wrongDefinition)
        vm.finish() // chưa nối xong
        vm.selectDefinition("a fruit")
        assertEquals(setOf("apple"), vm.playing().matched)

        vm.selectWord("cat")
        vm.selectDefinition("a fruit") // nghĩa đã nối rồi: bỏ qua, không tính sai
        vm.selectDefinition("an animal")
        assertTrue(vm.playing().isComplete)
        vm.finish()
        advanceUntilIdle()

        val result = (vm.state.value as MatchingQuizState.Done).result
        assertEquals(1 to 2, result.correct to result.total)
        assertEquals(listOf(QuizAnswerInput("apple", "an animal", "a fruit")), result.wrong)
        assertEquals(2, quiz.saved.single().second.size)
        assertEquals(1, studied)
    }
}
