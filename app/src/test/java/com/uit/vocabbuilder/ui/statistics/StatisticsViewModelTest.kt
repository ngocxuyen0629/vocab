package com.uit.vocabbuilder.ui.statistics

import com.uit.vocabbuilder.domain.model.QuizAnswer
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.StudyProgress
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordQuizStats
import com.uit.vocabbuilder.domain.repository.ProgressRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.FakeSavedWordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

/** Lịch sử giả trong bộ nhớ; thống kê tính lại từ danh sách phiên. */
private class FakeQuizRepository(initial: List<QuizSessionDetail> = emptyList()) : QuizRepository {
    val details = MutableStateFlow(initial)

    override suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>) = SaveQuizResult.Failed
    override val sessions: Flow<List<QuizSession>> = details.map { list -> list.map { it.session } }
    override fun sessionDetail(sessionId: Long) = details.map { list -> list.firstOrNull { it.session.id == sessionId } }
    override suspend fun clearHistory() {
        details.value = emptyList()
    }

    override val stats: Flow<QuizStats> = details.map { list ->
        QuizStats(
            sessionCount = list.size,
            totalQuestions = list.sumOf { it.session.totalQuestions },
            correctCount = list.sumOf { it.session.correctCount },
            wordsPracticed = list.flatMap { d -> d.answers.map { it.text } }.toSet().size,
            lastFinishedAt = list.maxOfOrNull { it.session.finishedAt },
        )
    }

    override fun weakWords(limit: Int): Flow<List<WordQuizStats>> = details.map { list ->
        list.flatMap { it.answers }.groupBy { it.text }
            .map { (text, a) -> WordQuizStats(text, a.size, a.count { it.isCorrect }) }
            .filter { it.wrongCount > 0 }.take(limit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val session = QuizSessionDetail(
        QuizSession(id = 7, startedAt = 0, finishedAt = 100, totalQuestions = 2, correctCount = 1),
        listOf(
            QuizAnswer(0, "apple", "a fruit", "a fruit", isCorrect = true),
            QuizAnswer(1, "cat", "a fruit", "an animal", isCorrect = false),
        ),
    )

    private val progress = object : ProgressRepository {
        override val progress = MutableStateFlow(StudyProgress(wordsByBox = listOf(1, 1)))
    }
    private var streakDays = 3
    private val streak = object : StudyStreak {
        override fun current() = streakDays
        override fun recordStudy() = Unit
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collect(vm: StatisticsViewModel) =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

    @Test
    fun `combines notebook counts, quiz stats, weak words and history`() = runTest(dispatcher) {
        val words = FakeSavedWordRepository(
            listOf(Word("apple", null, null, "a fruit", null, isKnown = true), Word("cat", null, null, "an animal", null)),
        )
        val vm = StatisticsViewModel(words, FakeQuizRepository(listOf(session)), progress, streak)
        assertTrue(vm.state.value.loading)
        collect(vm)
        advanceUntilIdle()

        val s = vm.state.value
        assertFalse(s.loading)
        assertEquals(WordCounts(total = 2, known = 1, favorite = 0), s.counts)
        assertEquals(0.5f, s.knownRatio)
        assertEquals(1, s.stats.sessionCount)
        assertEquals(0.5f, s.stats.accuracy)
        assertEquals(listOf("cat"), s.weakWords.map { it.text })
        assertEquals(listOf(7L), s.sessions.map { it.id })
        assertEquals(listOf(1, 1), s.progress.wordsByBox)
        assertEquals(3, s.streakDays)

        streakDays = 4
        vm.refreshStreak()
        advanceUntilIdle()
        assertEquals(4, vm.state.value.streakDays)
    }

    @Test
    fun `clearing history empties stats and sessions`() = runTest(dispatcher) {
        val vm = StatisticsViewModel(FakeSavedWordRepository(), FakeQuizRepository(listOf(session)), progress)
        collect(vm)
        advanceUntilIdle()

        vm.clearHistory()
        advanceUntilIdle()
        assertTrue(vm.state.value.sessions.isEmpty())
        assertEquals(QuizStats(), vm.state.value.stats)
        assertEquals(0f, vm.state.value.knownRatio)
    }

    @Test
    fun `session detail is loaded, then missing after history is cleared`() = runTest(dispatcher) {
        val quiz = FakeQuizRepository(listOf(session))
        val vm = QuizSessionViewModel(7, quiz)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(SessionDetailState.Loaded(session), vm.state.value)

        quiz.clearHistory()
        advanceUntilIdle()
        assertEquals(SessionDetailState.Missing, vm.state.value)
    }
}
