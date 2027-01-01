package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.TranslationResult

interface TranslationRepository {
    /** Dịch từ tiếng Anh sang tiếng Việt. Không bao giờ ném lỗi. */
    suspend fun toVietnamese(word: String): TranslationResult

    /** Dịch nguyên một câu (câu ví dụ) sang tiếng Việt. Không bao giờ ném lỗi. */
    suspend fun sentenceToVietnamese(sentence: String): TranslationResult
}
