package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.data.local.mapper.toDomain
import com.uit.vocabbuilder.data.local.mapper.toSavedWord
import com.uit.vocabbuilder.data.local.mapper.toWordDetail
import com.uit.vocabbuilder.domain.model.ReviewSchedule
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.model.WordFilter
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

    override fun search(query: String, filter: WordFilter, deckId: Long?): Flow<List<Word>> {
        val key = escapeLike(normalizeWord(query))
        val (favoriteOnly, known) = filter.toColumns()
        return dao.search(contains = "%$key%", prefix = "$key%", favoriteOnly = favoriteOnly, known = known, deckId = deckId)
            .map { rows -> rows.map { it.toDomain() } }
            .catch { logger.log("search saved words failed", it); emit(emptyList()) }
    }

    override val counts: Flow<WordCounts> = observeCounts(deckId = null)

    override fun countsInDeck(deckId: Long): Flow<WordCounts> = observeCounts(deckId)

    private fun observeCounts(deckId: Long?): Flow<WordCounts> = dao.observeCounts(deckId)
        .map { WordCounts(total = it.total, known = it.known, favorite = it.favorite) }
        .catch { logger.log("observe word counts failed", it); emit(WordCounts()) }

    override suspend fun update(text: String, definition: String, example: String?): Boolean {
        val newDefinition = definition.trim()
        if (newDefinition.isEmpty()) return false
        val newExample = example?.trim()?.takeIf { it.isNotEmpty() }
        return logger.guard("update word failed", false) {
            dao.updateContent(normalizeWord(text), newDefinition, newExample) > 0
        }
    }

    override suspend fun setKnown(text: String, known: Boolean): Boolean =
        logger.guard("set known failed", false) { dao.setKnown(normalizeWord(text), known) > 0 }

    override fun isFavorite(text: String): Flow<Boolean> = dao.observeFavorite(normalizeWord(text))
        .catch { logger.log("observe isFavorite failed", it); emit(false) }

    override suspend fun studyWords(filter: WordFilter, limit: Int, deckId: Long?): List<Word> {
        if (limit <= 0) return emptyList()
        val (favoriteOnly, known) = filter.toColumns()
        return logger.guard("load study words failed", emptyList()) {
            dao.random(favoriteOnly, known, limit, deckId).map { it.toDomain() }
        }
    }

    override suspend fun dueWords(limit: Int, deckId: Long?): List<Word> {
        if (limit <= 0) return emptyList()
        return logger.guard("load due words failed", emptyList()) {
            dao.due(clock.now(), limit, deckId).map { it.toDomain() }
        }
    }

    override fun dueCount(): Flow<Int> = dao.observeDueCount(clock.now())
        .catch { logger.log("observe due count failed", it); emit(0) }

    override suspend fun review(text: String, remembered: Boolean): Boolean {
        val key = normalizeWord(text)
        return logger.guard("review word failed", false) {
            val current = dao.getByWord(key) ?: return@guard false
            val step = ReviewSchedule.next(current.reviewBox, remembered, clock.now())
            dao.updateReview(key, remembered, step.box, step.dueAt) > 0
        }
    }

    override suspend fun distractors(text: String, count: Int): List<String> {
        if (count <= 0) return emptyList()
        return logger.guard("load distractors failed", emptyList()) {
            dao.randomDefinitionsExcept(normalizeWord(text), count)
        }
    }
}

/** Cột lọc tương ứng: (chỉ yêu thích, isKnown cần khớp hoặc null nếu không lọc). */
private fun WordFilter.toColumns(): Pair<Boolean, Boolean?> = when (this) {
    WordFilter.ALL -> false to null
    WordFilter.LEARNING -> false to false
    WordFilter.KNOWN -> false to true
    WordFilter.FAVORITE -> true to null
}

/** Escape ký tự đặc biệt của LIKE để người dùng gõ "%" hay "_" được tìm đúng nghĩa đen. */
private fun escapeLike(text: String): String =
    text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
