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
)

/** [answers] sắp theo [QuizAnswer.position]. */
data class QuizSessionDetail(val session: QuizSession, val answers: List<QuizAnswer>)

sealed interface SaveQuizResult {
    data class Saved(val sessionId: Long) : SaveQuizResult
    data object Failed : SaveQuizResult
}
