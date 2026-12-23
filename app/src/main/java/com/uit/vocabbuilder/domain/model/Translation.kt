package com.uit.vocabbuilder.domain.model

/** Kết quả dịch một từ sang tiếng Việt. */
sealed interface TranslationResult {
    data class Found(val text: String) : TranslationResult

    /** Mất mạng, hết hạn ngạch hoặc không có bản dịch; UI cho thử lại. */
    data object Unavailable : TranslationResult
}
