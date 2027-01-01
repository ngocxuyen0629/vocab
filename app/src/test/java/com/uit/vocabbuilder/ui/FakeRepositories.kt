package com.uit.vocabbuilder.ui

import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.TranslationResult
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.DeckRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.domain.repository.TranslationRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private fun key(text: String) = text.trim().lowercase()

/** Bản giả trong bộ nhớ của [SavedWordRepository] cho test ViewModel; mới lưu đứng đầu. */
class FakeSavedWordRepository(
    initial: List<Word> = emptyList(),
    /** Không phải Saved thì save() trả kết quả này mà không lưu gì. */
    var saveResult: SaveResult = SaveResult.Saved,
    /** true thì mọi thao tác ghi đều thất bại (trả false). */
    var failWrites: Boolean = false,
) : SavedWordRepository {
    val words = MutableStateFlow(initial)
    var saveCalls = 0

    /** id bộ -> các từ trong bộ, cho tham số deckId. */
    var deckTexts: Map<Long, Set<String>> = emptyMap()
    val searches = mutableListOf<Pair<String, WordFilter>>()

    override val savedWords: Flow<List<Word>> = words

    override fun isSaved(text: String) = words.map { list -> list.any { it.text == key(text) } }

    override suspend fun findSaved(text: String): WordDetail? =
        words.value.firstOrNull { it.text == key(text) }?.let {
            WordDetail(it.text, it.phonetic, listOf(Meaning(it.partOfSpeech, listOf(Definition(it.definition, it.example)))))
        }

    override suspend fun save(detail: WordDetail): SaveResult {
        saveCalls++
        if (saveResult != SaveResult.Saved) return saveResult
        if (words.value.any { it.text == key(detail.text) }) return SaveResult.AlreadyExists
        val def = detail.meanings.firstOrNull { it.definitions.isNotEmpty() }?.definitions?.first()
            ?: return SaveResult.Failed
        words.update { listOf(Word(key(detail.text), detail.phonetic, null, def.text, def.example)) + it }
        return SaveResult.Saved
    }

    override suspend fun delete(text: String): Boolean = write(text) { null }

    override val favoriteWords: Flow<List<Word>> = words.map { list -> list.filter { it.isFavorite } }

    override suspend fun setFavorite(text: String, favorite: Boolean) = write(text) { it.copy(isFavorite = favorite) }

    override fun search(query: String, filter: WordFilter, deckId: Long?): Flow<List<Word>> {
        searches += query to filter
        return words.map { list ->
            list.filter { key(query) in it.text && it.matches(filter) && it.inDeck(deckId) }
        }
    }

    override val counts: Flow<WordCounts> = words.map(::count)

    override fun countsInDeck(deckId: Long) = words.map { list -> count(list.filter { it.inDeck(deckId) }) }

    private fun count(list: List<Word>) =
        WordCounts(list.size, list.count { it.isKnown }, list.count { it.isFavorite })

    private fun Word.inDeck(deckId: Long?) = deckId == null || text in deckTexts[deckId].orEmpty()

    override suspend fun update(text: String, definition: String, example: String?): Boolean {
        if (definition.isBlank()) return false
        return write(text) { it.copy(definition = definition.trim(), example = example?.trim()?.ifEmpty { null }) }
    }

    override suspend fun setKnown(text: String, known: Boolean) = write(text) { it.copy(isKnown = known) }

    override fun isFavorite(text: String) =
        words.map { list -> list.any { it.text == key(text) && it.isFavorite } }

    override suspend fun studyWords(filter: WordFilter, limit: Int, deckId: Long?) =
        words.value.filter { it.matches(filter) && it.inDeck(deckId) }.take(limit)

    /** Mặc định mọi từ đều đến hạn; test đặt [dueTexts] để giới hạn. */
    var dueTexts: Set<String>? = null
    val reviews = mutableListOf<Pair<String, Boolean>>()

    override suspend fun dueWords(limit: Int, deckId: Long?) =
        words.value.filter { (dueTexts?.contains(it.text) ?: true) && it.inDeck(deckId) }.take(limit)

    override fun dueCount() = words.map { list -> list.count { dueTexts?.contains(it.text) ?: true } }

    override suspend fun review(text: String, remembered: Boolean): Boolean {
        reviews += key(text) to remembered
        return write(text) { it.copy(isKnown = remembered) }
    }

    override suspend fun distractors(text: String, count: Int) =
        words.value.filter { it.text != key(text) }.map { it.definition }.distinct().take(count)

    /** Áp [change] lên từ có khóa [text]; change trả null là xóa. false nếu không có từ hoặc đang giả lỗi. */
    private fun write(text: String, change: (Word) -> Word?): Boolean {
        if (failWrites || words.value.none { it.text == key(text) }) return false
        words.update { list -> list.mapNotNull { if (it.text == key(text)) change(it) else it } }
        return true
    }

    private fun Word.matches(filter: WordFilter) = when (filter) {
        WordFilter.ALL -> true
        WordFilter.LEARNING -> !isKnown
        WordFilter.KNOWN -> isKnown
        WordFilter.FAVORITE -> isFavorite
    }
}

/** Bản giả trong bộ nhớ của [DeckRepository]. */
class FakeDeckRepository(initial: List<Deck> = emptyList(), var failWrites: Boolean = false) : DeckRepository {
    override val decks = MutableStateFlow(initial)
    override val memberships = MutableStateFlow<Map<String, Set<Long>>>(emptyMap())

    override suspend fun create(name: String): DeckResult {
        if (failWrites) return DeckResult.Failed
        val id = decks.value.size + 1L
        decks.update { it + Deck(id, name) }
        return DeckResult.Saved(id)
    }

    override suspend fun rename(id: Long, name: String): DeckResult {
        if (failWrites) return DeckResult.Failed
        decks.update { list -> list.map { if (it.id == id) it.copy(name = name) else it } }
        return DeckResult.Saved(id)
    }

    override suspend fun delete(id: Long): Boolean {
        if (failWrites) return false
        decks.update { list -> list.filter { it.id != id } }
        return true
    }

    override suspend fun setDecks(text: String, deckIds: Set<Long>): Boolean {
        if (failWrites) return false
        memberships.update { it + (text to deckIds) }
        return true
    }
}

/** Bản giả của [SearchHistoryRepository]; [time] tăng sau mỗi lần ghi để thứ tự rõ ràng. */
class FakeSearchHistoryRepository(initial: List<SearchRecord> = emptyList()) : SearchHistoryRepository {
    val records = MutableStateFlow(initial)
    val recorded = mutableListOf<String>()
    private var time = 1_000L

    override fun recent(limit: Int): Flow<List<SearchRecord>> = records.map { it.take(limit) }

    override suspend fun record(text: String) {
        recorded += text
        val k = key(text)
        records.update { list -> listOf(SearchRecord(k, time++)) + list.filter { it.text != k } }
    }

    override suspend fun delete(text: String) = records.update { list -> list.filter { it.text != key(text) } }

    override suspend fun clear() {
        records.value = emptyList()
    }
}

/** Bản giả của [TranslationRepository]; [block] quyết định kết quả cho từng lần gọi. */
class FakeTranslationRepository(
    private val sentence: suspend (String) -> TranslationResult = { TranslationResult.Found("câu dịch") },
    private val block: suspend (String) -> TranslationResult = { TranslationResult.Found("xin chào") },
) : TranslationRepository {
    val calls = mutableListOf<String>()
    override suspend fun toVietnamese(word: String): TranslationResult {
        calls += word
        return block(word)
    }

    val sentences = mutableListOf<String>()
    override suspend fun sentenceToVietnamese(sentence: String): TranslationResult {
        sentences += sentence
        return this.sentence(sentence)
    }
}

/** Bản giả của [WordSuggestionRepository]: trả [byPrefix] theo chữ đã nhập, ghi lại các chữ được hỏi. */
class FakeSuggestionRepository(private val byPrefix: Map<String, List<String>> = emptyMap()) : WordSuggestionRepository {
    val requested = mutableListOf<String>()

    override suspend fun suggest(prefix: String): List<String> {
        requested += prefix
        return byPrefix[prefix].orEmpty()
    }
}

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }
}
