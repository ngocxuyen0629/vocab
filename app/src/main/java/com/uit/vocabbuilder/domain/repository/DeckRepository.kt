package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import kotlinx.coroutines.flow.Flow

/** Bộ từ (S6 #53). Lọc từ theo bộ nằm ở [SavedWordRepository] (tham số `deckId`). */
interface DeckRepository {
    /** Mọi bộ kèm số từ, theo tên. */
    val decks: Flow<List<Deck>>

    /** Từ đã lưu -> id các bộ chứa nó; từ không thuộc bộ nào thì không có mặt. */
    val memberships: Flow<Map<String, Set<Long>>>

    suspend fun create(name: String): DeckResult
    suspend fun rename(id: Long, name: String): DeckResult

    /** Chỉ xóa bộ; các từ trong bộ vẫn còn trong sổ. */
    suspend fun delete(id: Long): Boolean

    /** Đặt lại toàn bộ các bộ của một từ; false nếu từ chưa được lưu, bộ không tồn tại hoặc lỗi DB. */
    suspend fun setDecks(text: String, deckIds: Set<Long>): Boolean
}
