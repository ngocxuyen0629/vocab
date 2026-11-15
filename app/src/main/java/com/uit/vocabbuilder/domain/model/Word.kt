package com.uit.vocabbuilder.domain.model

/** Từ đã lưu: đúng một nghĩa. Khóa là [text] đã chuẩn hóa (trim + lowercase). */
data class Word(
    val text: String,
    val phonetic: String?,
    val partOfSpeech: String?,
    val definition: String,
    val example: String?,
    val isFavorite: Boolean = false,
)

/** Kết quả tra từ, chưa lưu; có thể nhiều nghĩa. */
data class WordDetail(
    val text: String,
    val phonetic: String?,
    val meanings: List<Meaning>,
)

data class Meaning(val partOfSpeech: String?, val definitions: List<Definition>)

data class Definition(val text: String, val example: String?)
