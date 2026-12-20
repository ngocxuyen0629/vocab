package com.uit.vocabbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.uit.vocabbuilder.data.local.entity.WordCacheEntity

@Dao
interface WordCacheDao {
    @Query("SELECT * FROM word_cache WHERE word = :word")
    suspend fun find(word: String): WordCacheEntity?

    @Upsert
    suspend fun upsert(entry: WordCacheEntity)

    /** Chỉ giữ [keep] từ tra gần nhất. */
    @Query(
        "DELETE FROM word_cache WHERE word NOT IN " +
            "(SELECT word FROM word_cache ORDER BY cachedAt DESC LIMIT :keep)",
    )
    suspend fun trimTo(keep: Int)

    @Transaction
    suspend fun put(entry: WordCacheEntity, keep: Int) {
        upsert(entry)
        trimTo(keep)
    }

    @Query("DELETE FROM word_cache")
    suspend fun clear()
}
