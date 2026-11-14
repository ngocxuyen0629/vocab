package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.SearchHistoryDao
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.data.local.mapper.toDomain
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Lỗi DB khi ghi/xóa lịch sử chỉ được ghi log, không ném ra ngoài,
 * để việc phụ này không làm hỏng màn tra từ.
 * Lỗi trong Flow [recent] làm Flow phát danh sách rỗng rồi kết thúc (xem docs/database-schema.md).
 */
class SearchHistoryRepositoryImpl(
    private val dao: SearchHistoryDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
    private val maxEntries: Int = MAX_ENTRIES,
) : SearchHistoryRepository {

    override fun recent(limit: Int): Flow<List<SearchRecord>> = dao.observeRecent(limit)
        .map { rows -> rows.map { it.toDomain() } }
        .catch { logger.log("observe search history failed", it); emit(emptyList()) }

    override suspend fun record(text: String) {
        val key = normalizeWord(text)
        if (key.isEmpty()) return
        logger.guard("record search failed", Unit) {
            dao.record(SearchHistoryEntity(word = key, searchedAt = clock.now()), keep = maxEntries)
        }
    }

    override suspend fun delete(text: String) {
        logger.guard("delete search failed", Unit) { dao.delete(normalizeWord(text)) }
    }

    override suspend fun clear() {
        logger.guard("clear search history failed", Unit) { dao.clear() }
    }

    companion object {
        /** Số dòng lịch sử tối đa giữ lại trong DB. */
        const val MAX_ENTRIES = 200
    }
}
