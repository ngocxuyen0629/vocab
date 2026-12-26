package com.uit.vocabbuilder.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Bộ từ do người dùng đặt (IELTS, công việc...); thêm ở v6. Tên không trùng nhau, không phân biệt hoa thường. */
@Entity(tableName = "decks", indices = [Index(value = ["name"], unique = true)])
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val createdAt: Long,
)

/** Từ nào thuộc bộ nào: một từ có thể ở nhiều bộ. Xóa từ hoặc xóa bộ thì chỉ mất liên kết. */
@Entity(
    tableName = "deck_words",
    primaryKeys = ["deckId", "wordId"],
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SavedWord::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["wordId"])],
)
data class DeckWordEntity(val deckId: Long, val wordId: Long)
