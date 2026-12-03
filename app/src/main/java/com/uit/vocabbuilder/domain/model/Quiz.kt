package com.uit.vocabbuilder.domain.model

/** UI gửi lên khi làm xong bài; không có isCorrect vì repository tự tính. */
data class QuizAnswerInput(
    val text: String,
    val chosenAnswer: String,
    val correctAnswer: String,
)

/** Câu trả lời đã lưu; giữ text và đáp án đúng để xem lại kể cả khi từ đã bị xóa. */
data class QuizAnswer(
    /** 0-based, đúng thứ tự UI gửi lên. */
    val position: Int,
    val text: String,
    val chosenAnswer: String,
    val correctAnswer: String,
    /** Do repository tính: chosenAnswer == correctAnswer. */
    val isCorrect: Boolean,
)

/** Phiên quiz chỉ được lưu khi làm xong nên luôn có [finishedAt]. */
data class QuizSession(
    val id: Long,
    val startedAt: Long,
    val finishedAt: Long,
    val totalQuestions: Int,
    val correctCount: Int,
) {
    /** Tỉ lệ đúng của phiên, từ 0 đến 1. */
    val accuracy: Float get() = ratio(correctCount, totalQuestions)
}

/** [answers] sắp theo [QuizAnswer.position]. */
data class QuizSessionDetail(val session: QuizSession, val answers: List<QuizAnswer>)

sealed interface SaveQuizResult {
    data class Saved(val sessionId: Long) : SaveQuizResult
    data object Failed : SaveQuizResult
}

/** Thống kê tổng hợp mọi phiên quiz đã lưu (#15). Chưa làm phiên nào thì mọi số là 0. */
data class QuizStats(
    val sessionCount: Int = 0,
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    /** Số từ khác nhau đã xuất hiện trong quiz (tính cả từ đã bị xóa khỏi sổ). */
    val wordsPracticed: Int = 0,
    /** Thời điểm làm xong phiên gần nhất; null nếu chưa có phiên. */
    val lastFinishedAt: Long? = null,
) {
    val wrongCount: Int get() = totalQuestions - correctCount

    /** Tỉ lệ đúng trên tổng số câu, từ 0 đến 1. */
    val accuracy: Float get() = ratio(correctCount, totalQuestions)
}

/** Kết quả quiz của một từ, gộp qua mọi phiên; dùng cho danh sách "từ hay sai". */
data class WordQuizStats(
    val text: String,
    val attempts: Int,
    val correctCount: Int,
) {
    val wrongCount: Int get() = attempts - correctCount
    val accuracy: Float get() = ratio(correctCount, attempts)
}

private fun ratio(part: Int, total: Int): Float = if (total == 0) 0f else part.toFloat() / total
