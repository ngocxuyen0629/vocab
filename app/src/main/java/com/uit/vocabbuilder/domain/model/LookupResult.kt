package com.uit.vocabbuilder.domain.model

/** Loại lỗi khi tra từ; UI tự chọn câu chữ trong strings.xml. */
sealed interface LookupError {
    data object NotFound : LookupError
    data object Network : LookupError
    data class Server(val code: Int) : LookupError

    /** JSON sai hoặc exception không lường trước. */
    data object Unknown : LookupError
}

sealed interface LookupResult {
    data class Found(val detail: WordDetail) : LookupResult
    data class Failed(val error: LookupError) : LookupResult
}
