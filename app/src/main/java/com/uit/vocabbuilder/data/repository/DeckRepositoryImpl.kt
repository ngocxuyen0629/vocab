package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.dao.DeckDao
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.domain.repository.DeckRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class DeckRepositoryImpl(
    private val dao: DeckDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : DeckRepository {

    override val decks: Flow<List<Deck>> = dao.observeDecks()
        .map { rows -> rows.map { Deck(it.id, it.name, it.wordCount) } }
        .catch { logger.log("observe decks failed", it); emit(emptyList()) }

    override val memberships: Flow<Map<String, Set<Long>>> = dao.observeMemberships()
        .map { rows -> rows.groupBy({ it.word }, { it.deckId }).mapValues { it.value.toSet() } }
        .catch { logger.log("observe deck memberships failed", it); emit(emptyMap()) }

    override suspend fun create(name: String): DeckResult = save(name, exceptId = null) { clean ->
        val id = dao.insert(DeckEntity(name = clean, createdAt = clock.now()))
        if (id == -1L) DeckResult.NameTaken else DeckResult.Saved(id)
    }

    override suspend fun rename(id: Long, name: String): DeckResult = save(name, exceptId = id) { clean ->
        if (dao.rename(id, clean) > 0) DeckResult.Saved(id) else DeckResult.Failed
    }

    override suspend fun delete(id: Long): Boolean =
        logger.guard("delete deck failed", false) { dao.delete(id) > 0 }

    override suspend fun setDecks(text: String, deckIds: Set<Long>): Boolean =
        logger.guard("set decks of word failed", false) { dao.setDecksOf(normalizeWord(text), deckIds) }

    private suspend fun save(name: String, exceptId: Long?, write: suspend (String) -> DeckResult): DeckResult {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > Deck.MAX_NAME_LENGTH) return DeckResult.InvalidName
        return logger.guard("save deck failed", DeckResult.Failed) {
            // NOCASE của SQLite chỉ gộp chữ ASCII; so thêm ở đây để "Du Lịch" và "DU LỊCH" cũng là trùng.
            val taken = dao.getAll().any { it.id != exceptId && it.name.equals(clean, ignoreCase = true) }
            if (taken) DeckResult.NameTaken else write(clean)
        }
    }
}
