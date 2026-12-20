package com.uit.vocabbuilder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bản sao kết quả tra từ gần nhất để xem lại khi mất mạng. [word] là từ đã chuẩn hóa người dùng gõ,
 * [json] là `WordDetail` dạng JSON (lưu cả nghĩa, ví dụ, phiên âm).
 */
@Entity(tableName = "word_cache", indices = [Index(value = ["cachedAt"])])
data class WordCacheEntity(
    @PrimaryKey val word: String,
    val json: String,
    val cachedAt: Long,
)
