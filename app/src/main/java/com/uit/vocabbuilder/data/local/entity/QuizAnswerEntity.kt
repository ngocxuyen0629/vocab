package com.uit.vocabbuilder.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Câu trả lời của một phiên. Lưu sẵn [word] và [correctAnswer] nên vẫn xem lại được
 * khi từ đã bị xóa khỏi danh sách; vì vậy không có khóa ngoại tới saved_words.
 */
@Entity(
    tableName = "quiz_answers",
    foreignKeys = [
        ForeignKey(
            entity = QuizSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId", "position"], unique = true)],
)
data class QuizAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val position: Int,
    val word: String,
    val chosenAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
)
