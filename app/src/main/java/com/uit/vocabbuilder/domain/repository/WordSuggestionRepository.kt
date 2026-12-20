package com.uit.vocabbuilder.domain.repository

interface WordSuggestionRepository {
    /**
     * Các từ bắt đầu bằng [prefix] (đã trim). Không ném exception: mất mạng, lỗi máy chủ hoặc
     * [prefix] quá ngắn/sai định dạng đều cho danh sách rỗng, vì gợi ý chỉ là phần phụ của ô tìm kiếm.
     */
    suspend fun suggest(prefix: String): List<String>
}
