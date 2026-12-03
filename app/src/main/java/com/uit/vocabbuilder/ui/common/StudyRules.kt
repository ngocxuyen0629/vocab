package com.uit.vocabbuilder.ui.common

import com.uit.vocabbuilder.domain.model.WordCounts

/** Điều kiện để bắt đầu học, dùng chung cho màn Sổ từ (nút học) và màn Trắc nghiệm. */
object StudyRules {
    /** Mỗi câu trắc nghiệm cần ít nhất một đáp án sai lấy từ từ khác. */
    const val QUIZ_MIN_WORDS = 2

    fun canFlashcard(counts: WordCounts): Boolean = counts.total > 0

    fun canQuiz(counts: WordCounts): Boolean = counts.total >= QUIZ_MIN_WORDS
}
