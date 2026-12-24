package com.uit.vocabbuilder.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.common.StudyRules
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MatchPair(val word: String, val definition: String)

sealed interface MatchingQuizState {
    data object Loading : MatchingQuizState

    /** Cần ít nhất [StudyRules.QUIZ_MIN_WORDS] từ có nghĩa khác nhau. */
    data object NotEnough : MatchingQuizState

    data class Playing(
        /** Theo thứ tự cột từ. */
        val pairs: List<MatchPair>,
        /** Thứ tự đã xáo của cột nghĩa. */
        val definitions: List<String>,
        val selectedWord: String? = null,
        /** Nghĩa vừa nối sai, để tô đỏ tới lần bấm kế tiếp. */
        val wrongDefinition: String? = null,
        /** Các từ đã nối đúng. */
        val matched: Set<String> = emptySet(),
        /** Lần nối **đầu tiên** của mỗi từ: đây là câu trả lời được chấm. */
        val answers: List<QuizAnswerInput> = emptyList(),
    ) : MatchingQuizState {
        val isComplete: Boolean get() = matched.size == pairs.size

        fun isMatched(definition: String): Boolean = pairs.any { it.definition == definition && it.word in matched }
    }

    data object Saving : MatchingQuizState

    data class Done(val result: QuizState.Finished) : MatchingQuizState
}

/**
 * Chế độ nối từ: chọn một từ rồi chọn nghĩa. Nối sai thì được nối lại cho đến khi xong, nhưng chỉ lần nối
 * đầu tiên của mỗi từ được tính điểm.
 */
class MatchingQuizViewModel(
    private val words: SavedWordRepository,
    private val quiz: QuizRepository,
    private val streak: StudyStreak = StudyStreak.None,
    private val now: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _state = MutableStateFlow<MatchingQuizState>(MatchingQuizState.Loading)
    val state: StateFlow<MatchingQuizState> = _state.asStateFlow()

    private var startedAt = 0L

    init {
        start()
    }

    fun start() {
        _state.value = MatchingQuizState.Loading
        viewModelScope.launch {
            // Hai từ cùng nghĩa thì nối kiểu nào cũng đúng, nên mỗi nghĩa chỉ lấy một từ.
            val pairs = words.studyWords(WordFilter.ALL, Int.MAX_VALUE)
                .distinctBy { it.definition }
                .take(PAIR_COUNT)
                .map { MatchPair(it.text, it.definition) }
            startedAt = now()
            _state.value = if (pairs.size < StudyRules.QUIZ_MIN_WORDS) {
                MatchingQuizState.NotEnough
            } else {
                MatchingQuizState.Playing(pairs, pairs.map { it.definition }.shuffled(random))
            }
        }
    }

    fun selectWord(word: String) = updatePlaying { state ->
        if (word in state.matched) state else state.copy(selectedWord = word, wrongDefinition = null)
    }

    /** Nối từ đang chọn với [definition]; chưa chọn từ hoặc nghĩa đã nối rồi thì bỏ qua. */
    fun selectDefinition(definition: String) = updatePlaying { state ->
        val pair = state.pairs.find { it.word == state.selectedWord }
        if (pair == null || state.isMatched(definition)) return@updatePlaying state
        val answers = if (state.answers.any { it.text == pair.word }) {
            state.answers
        } else {
            state.answers + QuizAnswerInput(pair.word, definition, pair.definition)
        }
        if (definition == pair.definition) {
            state.copy(selectedWord = null, wrongDefinition = null, matched = state.matched + pair.word, answers = answers)
        } else {
            state.copy(wrongDefinition = definition, answers = answers)
        }
    }

    fun finish() {
        val state = _state.value as? MatchingQuizState.Playing ?: return
        if (!state.isComplete) return
        _state.value = MatchingQuizState.Saving
        viewModelScope.launch {
            _state.value = MatchingQuizState.Done(finishQuiz(quiz, streak, startedAt, state.answers))
        }
    }

    private fun updatePlaying(change: (MatchingQuizState.Playing) -> MatchingQuizState.Playing) =
        _state.update { if (it is MatchingQuizState.Playing) change(it) else it }

    companion object {
        const val PAIR_COUNT = 5
    }
}
