package com.uit.vocabbuilder.data.local.dao

import com.uit.vocabbuilder.data.local.entity.SavedWord
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedWord>>

    @Query("SELECT COUNT(*) > 0 FROM saved_words WHERE word = :word")
    suspend fun exists(word: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWord)

    @Delete
    suspend fun delete(word: SavedWord)
}
