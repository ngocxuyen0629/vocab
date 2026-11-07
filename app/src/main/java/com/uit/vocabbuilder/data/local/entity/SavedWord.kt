package com.uit.vocabbuilder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "saved_words", indices = [Index(value = ["word"], unique = true)])
data class SavedWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val definition: String,
    val example: String? = null,
    val audioUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
