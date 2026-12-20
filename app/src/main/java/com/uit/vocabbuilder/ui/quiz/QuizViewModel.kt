package com.uit.vocabbuilder.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.ui.common.StudyRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Một câu: chọn nghĩa đúng của [word] trong [options] (đúng một phần tử bằng [correct]). */
data class QuizQuestion(val word: String, val phonetic: String?, val correct: String, val options: List<String>)

sealed interface QuizState {
    data object Loading : QuizState

    /** Không đủ từ để ra câu có đáp án sai (sổ ít hơn [StudyRules.QUIZ_MIN_WORDS] từ, hoặc mọi từ cùng nghĩa). */
    data class NotEnough(val wordCount: Int) : QuizState

    data class Playing(
        val questions: List<QuizQuestion>,
        val index: Int = 0,
        /** Đáp án đã chọn cho câu hiện tại; null là chưa chọn. */
        val picked: String? = null,
        val answers: List<QuizAnswerInput> = emptyList(),
    ) : QuizState {
        val question: QuizQuestion get() = questions[index]
        val correctCount: Int get() = answers.count { it.chosenAnswer == it.correctAnswer }
        val isLast: Boolean get() = index == questions.lastIndex
    }

    /** Đang lưu kết quả sau câu cuối. */
    data object Saving : QuizState

    data class Finished(
        val correct: Int,
        val total: Int,
        /** Các câu trả lời sai, để xem lại đáp án đúng. */
        val wrong: List<QuizAnswerInput>,
        /** false nếu không lưu được phiên (kết quả vẫn hiện nhưng không vào lịch sử). */
        val saved: Boolean,
    ) : QuizState
}

/**
 * Một lượt Trắc nghiệm: tối đa [QUESTION_COUNT] câu từ [SavedWordRepository.studyWords], đáp án sai từ
 * [SavedWordRepository.distractors] (không trùng nhau, không trùng nghĩa đúng). Câu không có đáp án sai
 * bị bỏ để không có câu sai cấu trúc. Làm xong thì lưu phiên bằng [QuizRepository.saveSession]; việc chấm
 * từng câu lúc lưu do repository làm, UI chỉ tô màu theo [QuizQuestion.correct].
 */
class QuizViewModel(
    private val words: SavedWordRepository,
    private val quiz: QuizRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
    private val streak: StudyStreak = StudyStreak.None,
) : ViewModel() {

    private val _state = MutableStateFlow<QuizState>(QuizState.Loading)
    val state: StateFlow<QuizState> = _state.asStateFlow()

    private var startedAt = 0L

    init {
        start()
    }

    fun start() {
        _state.value = QuizState.Loading
        viewModelScope.launch {
            val picked = words.studyWords(WordFilter.ALL, QUESTION_COUNT)
            val questions = if (picked.size < StudyRules.QUIZ_MIN_WORDS) {
                emptyList()
            } else {
                picked.mapNotNull { word ->
                    // distractors() đã loại trùng, nhưng lọc lại ở đây để chắc chắn không có câu 2 đáp án giống nhau.
                    val wrong = words.distractors(word.text, WRONG_OPTIONS).filter { it != word.definition }.distinct()
                    if (wrong.isEmpty()) {
                        null
                    } else {
                        QuizQuestion(word.text, word.phonetic, word.definition, (wrong + word.definition).shuffled(random))
                    }
                }
            }
            startedAt = now()
            _state.value = if (questions.isEmpty()) QuizState.NotEnough(picked.size) else QuizState.Playing(questions)
        }
    }

    /** Màn "chưa đủ từ" thì tải lại khi quay về tab (ViewModel được giữ khi chuyển tab). */
    fun refreshIfNotEnough() {
        if (_state.value is QuizState.NotEnough) start()
    }

    /** Chọn đáp án cho câu hiện tại; chỉ nhận lần chọn đầu. */
    fun pick(option: String) = _state.update { state ->
        if (state !is QuizState.Playing || state.picked != null) return@update state
        val q = state.question
        state.copy(picked = option, answers = state.answers + QuizAnswerInput(q.word, option, q.correct))
    }

    /** Sang câu kế; sau câu cuối thì lưu phiên và hiện kết quả. */
    fun next() {
        val state = _state.value as? QuizState.Playing ?: return
        if (state.picked == null) return
        if (!state.isLast) {
            _state.value = state.copy(index = state.index + 1, picked = null)
            return
        }
        _state.value = QuizState.Saving
        viewModelScope.launch {
            val result = quiz.saveSession(startedAt, state.answers)
            streak.recordStudy()
            _state.value = QuizState.Finished(
                correct = state.correctCount,
                total = state.answers.size,
                wrong = state.answers.filter { it.chosenAnswer != it.correctAnswer },
                saved = result is SaveQuizResult.Saved,
            )
        }
    }

    companion object {
        const val QUESTION_COUNT = 10
        const val WRONG_OPTIONS = 3
    }
}
