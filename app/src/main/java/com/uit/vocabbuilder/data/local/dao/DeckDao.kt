package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.entity.DeckWordEntity
import kotlinx.coroutines.flow.Flow

/** Kết quả của [DeckDao.observeDecks]; không phải bảng. */
data class DeckRow(val id: Long, val name: String, val wordCount: Int)

/** Kết quả của [DeckDao.observeMemberships]; không phải bảng. */
data class DeckMembershipRow(val word: String, val deckId: Long)

@Dao
interface DeckDao {
    /** Mọi bộ kèm số từ (bộ trống là 0), theo tên. */
    @Query(
        "SELECT d.id, d.name, COUNT(dw.wordId) AS wordCount FROM decks d " +
            "LEFT JOIN deck_words dw ON dw.deckId = d.id GROUP BY d.id ORDER BY d.name",
    )
    fun observeDecks(): Flow<List<DeckRow>>

    @Query(
        "SELECT s.word AS word, dw.deckId AS deckId FROM deck_words dw JOIN saved_words s ON s.id = dw.wordId",
    )
    fun observeMemberships(): Flow<List<DeckMembershipRow>>

    @Query("SELECT * FROM decks ORDER BY name")
    suspend fun getAll(): List<DeckEntity>

    /** Trả về id bộ mới, hoặc -1 nếu tên đã có. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(deck: DeckEntity): Long

    /** Trả về số dòng đã đổi (0 nếu không có bộ này). */
    @Query("UPDATE decks SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT id FROM saved_words WHERE word = :word")
    suspend fun wordId(word: String): Long?

    @Query("DELETE FROM deck_words WHERE wordId = :wordId")
    suspend fun clearDecksOf(wordId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addWords(rows: List<DeckWordEntity>)

    /** Thay toàn bộ các bộ của [word]; false nếu từ chưa được lưu. Bộ không tồn tại thì hủy cả thao tác. */
    @Transaction
    suspend fun setDecksOf(word: String, deckIds: Set<Long>): Boolean {
        val id = wordId(word) ?: return false
        clearDecksOf(id)
        addWords(deckIds.map { DeckWordEntity(it, id) })
        return true
    }
}
