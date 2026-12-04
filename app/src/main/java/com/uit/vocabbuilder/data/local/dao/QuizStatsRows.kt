package com.uit.vocabbuilder.data.local.dao

/** Kết quả của [QuizDao.observeStats]; không phải bảng. */
data class QuizStatsRow(
    val sessionCount: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val wordsPracticed: Int,
    val lastFinishedAt: Long?,
)

/** Kết quả của [QuizDao.observeWeakWords]; không phải bảng. */
data class WordQuizStatsRow(val word: String, val attempts: Int, val correctCount: Int)
