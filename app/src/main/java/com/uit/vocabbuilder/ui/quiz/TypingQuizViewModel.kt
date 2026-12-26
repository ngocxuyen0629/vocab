package com.uit.vocabbuilder.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Một câu gõ từ. [sentence] là câu ví dụ đã che từ (chỉ có ở chế độ điền từ); [hint] là nghĩa, cũng được
 * che từ để không lộ đáp án.
 */
data class TypingQuestion(val word: String, val sentence: String?, val hint: String)

sealed interface TypingQuizState {
    data object Loading : TypingQuizState

    /** Không có từ nào ra được câu (sổ trống, hoặc không từ nào có câu ví dụ chứa chính nó). */
    data object NotEnough : TypingQuizState

    data class Playing(
        val questions: List<TypingQuestion>,
        val index: Int = 0,
        /** Kết quả câu hiện tại; null là chưa trả lời. */
        val answer: QuizAnswerInput? = null,
        val answers: List<QuizAnswerInput> = emptyList(),
    ) : TypingQuizState {
        val question: TypingQuestion get() = questions[index]
        val isLast: Boolean get() = index == questions.lastIndex
        val isCorrect: Boolean get() = answer != null && answer.chosenAnswer == answer.correctAnswer
    }

    data object Saving : TypingQuizState

    data class Done(val result: QuizState.Finished) : TypingQuizState
}

/** Chế độ gõ từ: [QuizMode.FILL_BLANK] hoặc [QuizMode.LISTENING], chỉ khác nhau ở cách ra câu hỏi. */
class TypingQuizViewModel(
    private val mode: QuizMode,
    private val words: SavedWordRepository,
    private val quiz: QuizRepository,
    private val streak: StudyStreak = StudyStreak.None,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow<TypingQuizState>(TypingQuizState.Loading)
    val state: StateFlow<TypingQuizState> = _state.asStateFlow()

    private var startedAt = 0L

    init {
        start()
    }

    fun start() {
        _state.value = TypingQuizState.Loading
        viewModelScope.launch {
            // Lấy cả sổ rồi mới lọc: nhiều từ không có câu ví dụ, giới hạn trước thì dễ thiếu câu.
            val questions = words.studyWords(WordFilter.ALL, Int.MAX_VALUE)
                .asSequence()
                .mapNotNull(::question)
                .take(QuizViewModel.QUESTION_COUNT)
                .toList()
            startedAt = now()
            _state.value = if (questions.isEmpty()) TypingQuizState.NotEnough else TypingQuizState.Playing(questions)
        }
    }

    private fun question(word: Word): TypingQuestion? {
        val sentence = if (mode == QuizMode.FILL_BLANK) {
            word.example?.let { TypedAnswer.mask(it, word.text) } ?: return null
        } else {
            null
        }
        return TypingQuestion(word.text, sentence, TypedAnswer.mask(word.definition, word.text) ?: word.definition)
    }

    /** Chấm câu hiện tại; chỉ nhận lần đầu và bỏ qua ô trống. */
    fun submit(text: String) {
        val typed = TypedAnswer.normalize(text)
        if (typed.isNotEmpty()) record(typed)
    }

    /** "Không biết": tính là sai. */
    fun skip() = record(TypedAnswer.SKIPPED)

    private fun record(chosen: String) = _state.update { state ->
        if (state !is TypingQuizState.Playing || state.answer != null) return@update state
        val word = state.question.word
        // Từ khớp thì lưu đúng dạng trong sổ, vì repository chấm bằng cách so hai chuỗi.
        val answer = QuizAnswerInput(word, if (chosen == TypedAnswer.normalize(word)) word else chosen, word)
        state.copy(answer = answer, answers = state.answers + answer)
    }

    fun next() {
        val state = _state.value as? TypingQuizState.Playing ?: return
        if (state.answer == null) return
        if (!state.isLast) {
            _state.value = state.copy(index = state.index + 1, answer = null)
            return
        }
        _state.value = TypingQuizState.Saving
        viewModelScope.launch {
            _state.value = TypingQuizState.Done(finishQuiz(quiz, streak, startedAt, state.answers))
        }
    }
}

/** Chuẩn hóa chữ người dùng gõ và che từ trong câu. */
internal object TypedAnswer {
    const val SKIPPED = "—"
    const val BLANK = "_____"

    /** Không phân biệt hoa thường, khoảng trắng thừa và kiểu dấu nháy (bàn phím điện thoại hay gõ ’). */
    fun normalize(text: String): String =
        text.trim().lowercase().replace('’', '\'').replace(Regex("\\s+"), " ")

    /** Thay mọi chỗ [word] đứng riêng trong [text] bằng ô trống; null nếu câu không chứa đúng từ đó. */
    fun mask(text: String, word: String): String? {
        val pattern = normalize(word).split(' ').joinToString("\\s+") { Regex.escape(it) }.replace("'", "\\E['’]\\Q")
        val regex = Regex("(?<![\\p{L}\\p{N}])$pattern(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
        return if (regex.containsMatchIn(text)) regex.replace(text, BLANK) else null
    }
}
