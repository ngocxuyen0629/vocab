package com.uit.vocabbuilder.ui.quiz

import androidx.annotation.StringRes
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.SaveQuizResult
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.study.StudyStreak

/** Các chế độ ở tab Trắc nghiệm, theo thứ tự hiển thị. [name] nằm trong route nên đổi tên phải cẩn thận. */
enum class QuizMode(@StringRes val titleRes: Int, @StringRes val bodyRes: Int) {
    /** Chọn nghĩa đúng của từ ([QuizViewModel]). */
    CHOICE(R.string.quiz_mode_choice, R.string.quiz_mode_choice_body),

    /** Điền từ vào chỗ trống trong câu ví dụ ([TypingQuizViewModel]). */
    FILL_BLANK(R.string.quiz_mode_fill, R.string.quiz_mode_fill_body),

    /** Nghe rồi gõ lại từ ([TypingQuizViewModel]). */
    LISTENING(R.string.quiz_mode_listening, R.string.quiz_mode_listening_body),

    /** Nối từ với nghĩa ([MatchingQuizViewModel]). */
    MATCHING(R.string.quiz_mode_matching, R.string.quiz_mode_matching_body),
}

/** Lưu bài vừa làm vào thống kê, ghi chuỗi ngày học và trả về kết quả; dùng chung cho mọi chế độ. */
internal suspend fun finishQuiz(
    quiz: QuizRepository,
    streak: StudyStreak,
    startedAt: Long,
    answers: List<QuizAnswerInput>,
): QuizState.Finished {
    val result = quiz.saveSession(startedAt, answers)
    streak.recordStudy()
    val wrong = answers.filter { it.chosenAnswer != it.correctAnswer }
    return QuizState.Finished(
        correct = answers.size - wrong.size,
        total = answers.size,
        wrong = wrong,
        saved = result is SaveQuizResult.Saved,
    )
}
