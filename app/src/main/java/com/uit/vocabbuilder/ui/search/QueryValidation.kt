package com.uit.vocabbuilder.ui.search

/** Kết quả kiểm tra ô tìm kiếm trước khi mở màn Chi tiết. */
sealed interface QueryValidation {
    data class Valid(val word: String) : QueryValidation
    data object Empty : QueryValidation
    data object Invalid : QueryValidation
}

/** Chữ cái tiếng Anh, cho phép cụm từ nối bằng dấu cách, '-' hoặc '\'' (vd. "ice cream", "o'clock"). */
private val WORD_PATTERN = Regex("""^[A-Za-z]+(?:[ '-][A-Za-z]+)*$""")

fun validateQuery(raw: String): QueryValidation {
    val word = raw.trim().replace(Regex("""\s+"""), " ")
    return when {
        word.isEmpty() -> QueryValidation.Empty
        !WORD_PATTERN.matches(word) -> QueryValidation.Invalid
        else -> QueryValidation.Valid(word)
    }
}
