package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.TranslationResult

interface TranslationRepository {
    /** Dịch từ tiếng Anh sang tiếng Việt. Không bao giờ ném lỗi. */
    suspend fun toVietnamese(word: String): TranslationResult
}
