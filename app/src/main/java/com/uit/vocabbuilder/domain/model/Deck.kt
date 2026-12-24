package com.uit.vocabbuilder.domain.model

/** Bộ từ (nhãn) do người dùng tạo; một từ có thể thuộc nhiều bộ. */
data class Deck(val id: Long, val name: String, val wordCount: Int = 0) {
    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}

/** Kết quả tạo hoặc đổi tên bộ. */
sealed interface DeckResult {
    data class Saved(val id: Long) : DeckResult

    /** Tên trống hoặc dài quá [Deck.MAX_NAME_LENGTH]. */
    data object InvalidName : DeckResult

    /** Đã có bộ khác cùng tên (không phân biệt hoa thường). */
    data object NameTaken : DeckResult
    data object Failed : DeckResult
}
