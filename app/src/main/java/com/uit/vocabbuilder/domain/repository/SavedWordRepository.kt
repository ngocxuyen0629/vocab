package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordDetail
import kotlinx.coroutines.flow.Flow

interface SavedWordRepository {
    val savedWords: Flow<List<Word>>
    fun isSaved(text: String): Flow<Boolean>

    /** Từ đã lưu dưới dạng chi tiết (một nghĩa), dùng khi offline; null nếu chưa lưu hoặc lỗi DB. */
    suspend fun findSaved(text: String): WordDetail?

    /** Lưu định nghĩa đầu tiên của nghĩa đầu tiên có định nghĩa; không có thì trả Failed. */
    suspend fun save(detail: WordDetail): SaveResult

    /** true nếu đã xóa. Xóa từ thì mất luôn đánh dấu yêu thích. */
    suspend fun delete(text: String): Boolean

    val favoriteWords: Flow<List<Word>>

    /** false nếu từ chưa được lưu. */
    suspend fun setFavorite(text: String, favorite: Boolean): Boolean
}
