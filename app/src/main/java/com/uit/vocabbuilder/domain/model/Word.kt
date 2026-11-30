package com.uit.vocabbuilder.domain.model

/** Từ đã lưu: đúng một nghĩa. Khóa là [text] đã chuẩn hóa (trim + lowercase). */
data class Word(
    val text: String,
    val phonetic: String?,
    val partOfSpeech: String?,
    val definition: String,
    val example: String?,
    val isFavorite: Boolean = false,
    /** Người dùng đánh dấu "đã biết"; false nghĩa là "chưa nhớ" (đang học). */
    val isKnown: Boolean = false,
)

/** Kết quả tra từ, chưa lưu; có thể nhiều nghĩa. */
data class WordDetail(
    val text: String,
    val phonetic: String?,
    val meanings: List<Meaning>,
)

data class Meaning(val partOfSpeech: String?, val definitions: List<Definition>)

data class Definition(val text: String, val example: String?)

/** Bộ lọc của sổ từ, dùng chung cho màn Đã lưu và các truy vấn cho Flashcard/Quiz. */
enum class WordFilter {
    ALL,

    /** Chưa nhớ: isKnown = false. */
    LEARNING,

    /** Đã biết: isKnown = true. */
    KNOWN,
    FAVORITE,
}

/** Số từ theo từng bộ lọc, để hiện trên chip lọc và kiểm tra đủ từ để học. */
data class WordCounts(val total: Int = 0, val known: Int = 0, val favorite: Int = 0) {
    val learning: Int get() = total - known

    fun of(filter: WordFilter): Int = when (filter) {
        WordFilter.ALL -> total
        WordFilter.LEARNING -> learning
        WordFilter.KNOWN -> known
        WordFilter.FAVORITE -> favorite
    }
}
