package com.uit.vocabbuilder.domain.model

/** Kết quả dịch một từ sang tiếng Việt. */
sealed interface TranslationResult {
    data class Found(val text: String) : TranslationResult

    /** Mất mạng hoặc hết hạn ngạch; UI cho thử lại. */
    data object Unavailable : TranslationResult

    /**
     * API trả lời được nhưng không có nghĩa tiếng Việt đáng tin: từ mượn (radio, video) được trả lại
     * y nguyên, hoặc chỉ có mẩu câu không liên quan. Thử lại cũng ra như cũ nên UI ẩn dòng dịch.
     */
    data object NoTranslation : TranslationResult
}
