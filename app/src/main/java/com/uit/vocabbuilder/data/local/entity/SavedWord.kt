package com.uit.vocabbuilder.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Từ đã lưu. [word] đã chuẩn hóa (trim + lowercase) và là khóa duy nhất. */
@Entity(tableName = "saved_words", indices = [Index(value = ["word"], unique = true)])
data class SavedWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val definition: String,
    val example: String? = null,
    val audioUrl: String? = null,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
    /** "Đã biết" (true) hay "chưa nhớ" (false); thêm ở v3. */
    @ColumnInfo(defaultValue = "0") val isKnown: Boolean = false,
    /** Hộp ôn tập Leitner 0..6 (xem ReviewSchedule); thêm ở v5. */
    @ColumnInfo(defaultValue = "0") val reviewBox: Int = 0,
    /** Thời điểm (epoch ms) đến hạn ôn; 0 là đến hạn ngay (từ mới). Thêm ở v5. */
    @ColumnInfo(defaultValue = "0") val dueAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
)
