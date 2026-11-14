package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SearchHistoryEntity>>

    @Upsert
    suspend fun upsert(entry: SearchHistoryEntity)

    /** Chỉ giữ [keep] dòng mới nhất. */
    @Query(
        "DELETE FROM search_history WHERE word NOT IN " +
            "(SELECT word FROM search_history ORDER BY searchedAt DESC LIMIT :keep)",
    )
    suspend fun trimTo(keep: Int)

    /** Ghi (hoặc đưa lên đầu) một từ rồi cắt bớt, trong cùng một transaction. */
    @Transaction
    suspend fun record(entry: SearchHistoryEntity, keep: Int) {
        upsert(entry)
        trimTo(keep)
    }

    @Query("DELETE FROM search_history WHERE word = :word")
    suspend fun delete(word: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}
