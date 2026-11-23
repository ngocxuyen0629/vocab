package com.uit.vocabbuilder.data.local.dao

import androidx.paging.PagingSource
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

    /**
     * Bản phân trang của [observeAll]: Room tự sinh PagingSource (key là vị trí dòng) và tự
     * vô hiệu hoá nó khi bảng saved_words đổi, nên danh sách cập nhật mà không cần code thêm.
     */
    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    fun pagingSource(): PagingSource<Int, SavedWord>

    /** Tổng số từ đã lưu, cho bộ đếm "Đã tải X / tổng" của demo mà không phải đọc cả bảng. */
    @Query("SELECT COUNT(*) FROM saved_words")
    fun observeCount(): Flow<Int>

    /** Tìm trong sổ từ theo trang; [q] khớp một phần của từ. */
    @Query("SELECT * FROM saved_words WHERE word LIKE '%' || :q || '%' ORDER BY createdAt DESC")
    fun searchPagingSource(q: String): PagingSource<Int, SavedWord>

    @Query("SELECT * FROM saved_words WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<SavedWord>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_words WHERE word = :word)")
    fun observeExists(word: String): Flow<Boolean>

    /** Trả về id dòng mới, hoặc -1 nếu từ đã tồn tại. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWord): Long

    /** Chèn nhiều từ một lượt (dùng cho dữ liệu mẫu); từ đã tồn tại bị bỏ qua. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<SavedWord>)

    /** Trả về số dòng đã xóa. */
    @Query("DELETE FROM saved_words WHERE word = :word")
    suspend fun deleteByWord(word: String): Int

    /** Trả về số dòng đã cập nhật (0 nếu từ chưa được lưu). */
    @Query("UPDATE saved_words SET isFavorite = :favorite WHERE word = :word")
    suspend fun setFavorite(word: String, favorite: Boolean): Int

    // Hai hàm dưới chỉ để WordRepository cũ chạy tiếp cho tới khi UI chuyển sang SavedWordRepository.
    @Query("SELECT COUNT(*) > 0 FROM saved_words WHERE word = :word")
    suspend fun exists(word: String): Boolean

    @Delete
    suspend fun delete(word: SavedWord)
}
