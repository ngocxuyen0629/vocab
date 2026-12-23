package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.entity.DeckWordEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord

/** Ảnh chụp sổ từ tại một thời điểm. */
data class NotebookSnapshot(
    val words: List<SavedWord>,
    val decks: List<DeckEntity>,
    val deckWords: List<DeckWordEntity>,
)

/** Một từ cần nhập: [toEntity] nhận dòng đang có (null nếu là từ mới) và trả dòng cần ghi. */
class ImportWord(val word: String, val decks: List<String>, val toEntity: (existing: SavedWord?) -> SavedWord)

data class ImportCounts(val added: Int, val replaced: Int, val skipped: Int)

/** Đọc và ghi cả sổ từ trong một transaction, cho việc xuất / nhập file. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC, id DESC")
    suspend fun words(): List<SavedWord>

    @Query("SELECT * FROM decks ORDER BY name")
    suspend fun decks(): List<DeckEntity>

    @Query("SELECT * FROM deck_words")
    suspend fun deckWords(): List<DeckWordEntity>

    @Transaction
    suspend fun snapshot(): NotebookSnapshot = NotebookSnapshot(words(), decks(), deckWords())

    @Query("SELECT * FROM saved_words WHERE word = :word")
    suspend fun findWord(word: String): SavedWord?

    @Insert
    suspend fun insertWord(word: SavedWord): Long

    @Update
    suspend fun updateWord(word: SavedWord)

    @Insert
    suspend fun insertDeck(deck: DeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkWords(rows: List<DeckWordEntity>)

    /**
     * Ghi [words] và [deckNames]. Từ đã có thì bỏ qua, hoặc thay nếu [replace] (giữ id nên
     * không mất liên kết bộ). Bộ được ghép theo tên không phân biệt hoa thường. Lỗi giữa chừng thì hoàn tác hết.
     */
    @Transaction
    suspend fun importAll(
        words: List<ImportWord>,
        deckNames: List<String>,
        replace: Boolean,
        now: Long,
    ): ImportCounts {
        val deckIds = decks().associateTo(mutableMapOf()) { it.name.lowercase() to it.id }
        suspend fun deckId(name: String): Long =
            deckIds[name.lowercase()] ?: insertDeck(DeckEntity(name = name, createdAt = now)).also { deckIds[name.lowercase()] = it }

        var added = 0
        var replaced = 0
        var skipped = 0
        deckNames.forEach { deckId(it) }
        words.forEach { word ->
            val existing = findWord(word.word)
            val id = when {
                existing == null -> insertWord(word.toEntity(null)).also { added++ }
                replace -> existing.id.also {
                    updateWord(word.toEntity(existing).copy(id = it))
                    replaced++
                }
                else -> {
                    skipped++
                    return@forEach
                }
            }
            linkWords(word.decks.map { DeckWordEntity(deckId(it), id) })
        }
        return ImportCounts(added, replaced, skipped)
    }
}
