package com.uit.vocabbuilder.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Phiên quiz đã làm xong (không lưu phiên dở dang). */
@Entity(tableName = "quiz_sessions")
data class QuizSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long,
    val totalQuestions: Int,
    val correctCount: Int,
)
