package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Kết quả của [ProgressDao.observeScores]; không phải bảng. */
data class QuizScoreRow(val finishedAt: Long, val correctCount: Int, val totalQuestions: Int)

/** Kết quả của [ProgressDao.observeBoxes]; không phải bảng. */
data class BoxCountRow(val box: Int, val count: Int)

/**
 * Trả mốc thời gian thô thay vì gộp theo ngày trong SQL: ngày phải tính theo giờ địa phương **tại mốc đó**
 * (giờ mùa hè đổi độ lệch), cùng cách với Days.epochDay của chuỗi ngày học.
 */
@Dao
interface ProgressDao {
    @Query("SELECT createdAt FROM saved_words WHERE createdAt >= :from")
    fun observeCreatedAt(from: Long): Flow<List<Long>>

    @Query("SELECT finishedAt, correctCount, totalQuestions FROM quiz_sessions WHERE finishedAt >= :from")
    fun observeScores(from: Long): Flow<List<QuizScoreRow>>

    /** Hộp không có từ nào thì không có dòng. */
    @Query("SELECT reviewBox AS box, COUNT(*) AS count FROM saved_words GROUP BY reviewBox")
    fun observeBoxes(): Flow<List<BoxCountRow>>
}
