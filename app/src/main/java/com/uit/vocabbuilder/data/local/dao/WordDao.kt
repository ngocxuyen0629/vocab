package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.uit.vocabbuilder.data.local.entity.SavedWord
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedWord>>

    @Query("SELECT * FROM saved_words WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<SavedWord>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_words WHERE word = :word)")
    fun observeExists(word: String): Flow<Boolean>

    /** Null nếu từ chưa được lưu. */
    @Query("SELECT * FROM saved_words WHERE word = :word")
    suspend fun getByWord(word: String): SavedWord?

    /** Trả về id dòng mới, hoặc -1 nếu từ đã tồn tại. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWord): Long

    /** Trả về số dòng đã xóa. */
    @Query("DELETE FROM saved_words WHERE word = :word")
    suspend fun deleteByWord(word: String): Int

    /** Trả về số dòng đã cập nhật (0 nếu từ chưa được lưu). */
    @Query("UPDATE saved_words SET isFavorite = :favorite WHERE word = :word")
    suspend fun setFavorite(word: String, favorite: Boolean): Int

    /**
     * Tìm theo từ và lọc trong một câu truy vấn. [contains]/[prefix] là mẫu LIKE đã escape bằng '\'.
     * [favoriteOnly] = true chỉ lấy từ yêu thích; [known] = null là không lọc theo trạng thái học;
     * [deckId] = null là không lọc theo bộ (cùng ý nghĩa ở các truy vấn bên dưới).
     */
    @Query(
        "SELECT * FROM saved_words " +
            "WHERE word LIKE :contains ESCAPE '\\' " +
            "AND (:favoriteOnly = 0 OR isFavorite = 1) " +
            "AND (:known IS NULL OR isKnown = :known) " +
            "AND (:deckId IS NULL OR id IN (SELECT wordId FROM deck_words WHERE deckId = :deckId)) " +
            "ORDER BY CASE WHEN word LIKE :prefix ESCAPE '\\' THEN 0 ELSE 1 END, createdAt DESC",
    )
    fun search(
        contains: String,
        prefix: String,
        favoriteOnly: Boolean,
        known: Boolean?,
        deckId: Long? = null,
    ): Flow<List<SavedWord>>

    @Query(
        "SELECT COUNT(*) AS total, COALESCE(SUM(isKnown), 0) AS known, " +
            "COALESCE(SUM(isFavorite), 0) AS favorite FROM saved_words " +
            "WHERE (:deckId IS NULL OR id IN (SELECT wordId FROM deck_words WHERE deckId = :deckId))",
    )
    fun observeCounts(deckId: Long? = null): Flow<WordCountsRow>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_words WHERE word = :word AND isFavorite = 1)")
    fun observeFavorite(word: String): Flow<Boolean>

    /** Trả về số dòng đã cập nhật (0 nếu từ chưa được lưu). */
    @Query("UPDATE saved_words SET definition = :definition, example = :example WHERE word = :word")
    suspend fun updateContent(word: String, definition: String, example: String?): Int

    /** Trả về số dòng đã cập nhật (0 nếu từ chưa được lưu). */
    @Query("UPDATE saved_words SET isKnown = :known WHERE word = :word")
    suspend fun setKnown(word: String, known: Boolean): Int

    /** Từ đã đến hạn ôn ([dueAt] <= [now]), hạn cũ nhất trước, cùng hạn thì ngẫu nhiên. */
    @Query(
        "SELECT * FROM saved_words WHERE dueAt <= :now " +
            "AND (:deckId IS NULL OR id IN (SELECT wordId FROM deck_words WHERE deckId = :deckId)) " +
            "ORDER BY dueAt ASC, RANDOM() LIMIT :limit",
    )
    suspend fun due(now: Long, limit: Int, deckId: Long? = null): List<SavedWord>

    @Query("SELECT COUNT(*) FROM saved_words WHERE dueAt <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    /** Ghi kết quả một lần ôn. Trả về số dòng đã cập nhật (0 nếu từ chưa được lưu). */
    @Query("UPDATE saved_words SET isKnown = :known, reviewBox = :box, dueAt = :dueAt WHERE word = :word")
    suspend fun updateReview(word: String, known: Boolean, box: Int, dueAt: Long): Int

    /** Ngẫu nhiên tối đa [limit] từ, cùng ý nghĩa [favoriteOnly]/[known] như [search]. */
    @Query(
        "SELECT * FROM saved_words " +
            "WHERE (:favoriteOnly = 0 OR isFavorite = 1) AND (:known IS NULL OR isKnown = :known) " +
            "AND (:deckId IS NULL OR id IN (SELECT wordId FROM deck_words WHERE deckId = :deckId)) " +
            "ORDER BY RANDOM() LIMIT :limit",
    )
    suspend fun random(favoriteOnly: Boolean, known: Boolean?, limit: Int, deckId: Long? = null): List<SavedWord>

    /** Định nghĩa ngẫu nhiên, không trùng nhau, của các từ khác [word] và khác định nghĩa của [word]. */
    @Query(
        "SELECT definition FROM saved_words " +
            "WHERE word != :word AND definition NOT IN " +
            "(SELECT definition FROM saved_words WHERE word = :word) " +
            "GROUP BY definition ORDER BY RANDOM() LIMIT :count",
    )
    suspend fun randomDefinitionsExcept(word: String, count: Int): List<String>

    // Hai hàm dưới chỉ để WordRepository cũ chạy tiếp cho tới khi UI chuyển sang SavedWordRepository.
    @Query("SELECT COUNT(*) > 0 FROM saved_words WHERE word = :word")
    suspend fun exists(word: String): Boolean

    @Delete
    suspend fun delete(word: SavedWord)
}
