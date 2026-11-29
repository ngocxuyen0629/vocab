package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.data.local.mapper.toDomain
import com.uit.vocabbuilder.data.local.mapper.toSavedWord
import com.uit.vocabbuilder.data.local.mapper.toWordDetail
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Lỗi DB trong các Flow được bắt bằng `catch`: Flow phát giá trị rỗng/false rồi **kết thúc**,
 * không nhận cập nhật nữa cho tới khi màn hình collect lại (xem docs/database-schema.md).
 */
class SavedWordRepositoryImpl(
    private val dao: WordDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : SavedWordRepository {

    override val savedWords: Flow<List<Word>> = dao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .catch { logger.log("observe saved words failed", it); emit(emptyList()) }

    override fun isSaved(text: String): Flow<Boolean> = dao.observeExists(normalizeWord(text))
        .catch { logger.log("observe isSaved failed", it); emit(false) }

    override suspend fun findSaved(text: String): WordDetail? =
        logger.guard("get saved word failed", null) { dao.getByWord(normalizeWord(text))?.toWordDetail() }

    override suspend fun save(detail: WordDetail): SaveResult {
        val entity = detail.toSavedWord(createdAt = clock.now()) ?: return SaveResult.Failed
        return logger.guard("save word failed", SaveResult.Failed) {
            if (dao.insert(entity) == -1L) SaveResult.AlreadyExists else SaveResult.Saved
        }
    }

    override suspend fun delete(text: String): Boolean =
        logger.guard("delete word failed", false) { dao.deleteByWord(normalizeWord(text)) > 0 }

    override val favoriteWords: Flow<List<Word>> = dao.observeFavorites()
        .map { rows -> rows.map { it.toDomain() } }
        .catch { logger.log("observe favorites failed", it); emit(emptyList()) }

    override suspend fun setFavorite(text: String, favorite: Boolean): Boolean =
        logger.guard("set favorite failed", false) { dao.setFavorite(normalizeWord(text), favorite) > 0 }
}
