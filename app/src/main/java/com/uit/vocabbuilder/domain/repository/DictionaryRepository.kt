package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.LookupResult

interface DictionaryRepository {
    /** Chỉ tra từ, không có tác dụng phụ (không ghi lịch sử). */
    suspend fun lookup(word: String): LookupResult
}
