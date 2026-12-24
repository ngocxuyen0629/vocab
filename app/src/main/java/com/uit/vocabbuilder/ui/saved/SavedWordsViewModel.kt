package com.uit.vocabbuilder.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.DeckRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Nội dung danh sách, loại trừ nhau. */
sealed interface SavedListState {
    data object Loading : SavedListState

    /** Sổ từ trống hoàn toàn: gợi ý đi tra và lưu từ. */
    data object NoWords : SavedListState

    /** Có từ nhưng không từ nào khớp tìm kiếm / bộ lọc: gợi ý xóa bộ lọc. */
    data object NoMatches : SavedListState
    data class Content(val words: List<Word>) : SavedListState
}

/** Thông báo một lần (snackbar). */
sealed interface SavedMessage {
    val word: String

    data class Deleted(override val word: String) : SavedMessage
    data class DeleteFailed(override val word: String) : SavedMessage
    data class Updated(override val word: String) : SavedMessage
    data class UpdateFailed(override val word: String) : SavedMessage

    /** Đổi yêu thích / đã biết thất bại. */
    data class ChangeFailed(override val word: String) : SavedMessage

    /**
     * Đã đổi "đã biết" / "chưa nhớ" khi đang lọc theo trạng thái học, nên từ vừa rời khỏi danh sách.
     * Snackbar có nút Hoàn tác ([SavedWordsViewModel.undoKnown]).
     */
    data class KnownChanged(override val word: String, val known: Boolean) : SavedMessage
}

data class SavedUiState(
    val query: String = "",
    val filter: WordFilter = WordFilter.ALL,
    /** Số từ của cả sổ. */
    val counts: WordCounts = WordCounts(),
    /** Số từ hiện trên chip lọc: của bộ đang chọn, hoặc bằng [counts] nếu không chọn bộ. */
    val filterCounts: WordCounts = counts,
    val decks: List<Deck> = emptyList(),
    /** Bộ đang lọc; null là mọi bộ. */
    val deckId: Long? = null,
    /** Từ -> id các bộ chứa nó. */
    val memberships: Map<String, Set<Long>> = emptyMap(),
    val list: SavedListState = SavedListState.Loading,
    val message: SavedMessage? = null,
) {
    fun decksOf(word: Word): List<Deck> {
        val ids = memberships[word.text] ?: return emptyList()
        return decks.filter { it.id in ids }
    }
}

/** Màn Đã lưu (sổ từ): tìm kiếm, lọc, sửa, xóa, đánh dấu yêu thích / đã biết, chia bộ. */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedWordsViewModel(
    private val repo: SavedWordRepository,
    private val deckRepo: DeckRepository,
) : ViewModel() {

    private data class Criteria(val query: String, val filter: WordFilter, val deckId: Long?)
    private data class DeckInfo(val decks: List<Deck>, val memberships: Map<String, Set<Long>>)
    private data class Counts(val all: WordCounts, val inScope: WordCounts)

    private val _query = MutableStateFlow("")

    /** Ô tìm kiếm đọc thẳng từ đây (không qua [state]) để gõ nhanh không bị mất ký tự. */
    val query: StateFlow<String> = _query.asStateFlow()

    private val filter = MutableStateFlow(WordFilter.ALL)
    private val message = MutableStateFlow<SavedMessage?>(null)

    private val pickedDeck = MutableStateFlow<Long?>(null)

    /** Bộ đang chọn mà vừa bị xóa thì coi như chọn mọi bộ. */
    private val deckId = combine(pickedDeck, deckRepo.decks) { id, decks -> id?.takeIf { decks.any { d -> d.id == it } } }
        .distinctUntilChanged()

    private val criteria = combine(_query, filter, deckId, ::Criteria)
    private val results = criteria.flatMapLatest { repo.search(it.query, it.filter, it.deckId) }
    private val counts = deckId.flatMapLatest { id ->
        if (id == null) repo.counts.map { Counts(it, it) } else combine(repo.counts, repo.countsInDeck(id), ::Counts)
    }
    private val deckInfo = combine(deckRepo.decks, deckRepo.memberships, ::DeckInfo)

    val state: StateFlow<SavedUiState> =
        combine(criteria, counts, results, deckInfo, message) { by, counts, words, info, msg ->
            val list = when {
                words.isNotEmpty() -> SavedListState.Content(words)
                counts.all.total == 0 -> SavedListState.NoWords
                else -> SavedListState.NoMatches
            }
            SavedUiState(
                query = by.query,
                filter = by.filter,
                counts = counts.all,
                filterCounts = counts.inScope,
                decks = info.decks,
                deckId = by.deckId,
                memberships = info.memberships,
                list = list,
                message = msg,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onFilterChange(value: WordFilter) {
        filter.value = value
    }

    /** null là mọi bộ. */
    fun onDeckChange(id: Long?) {
        pickedDeck.value = id
    }

    suspend fun createDeck(name: String): DeckResult = deckRepo.create(name)

    suspend fun renameDeck(id: Long, name: String): DeckResult = deckRepo.rename(id, name)

    suspend fun deleteDeck(id: Long): Boolean = deckRepo.delete(id)

    fun setDecks(word: String, deckIds: Set<Long>) {
        viewModelScope.launch {
            if (!deckRepo.setDecks(word, deckIds)) message.value = SavedMessage.ChangeFailed(word)
        }
    }

    fun clearFilters() {
        _query.value = ""
        pickedDeck.value = null
        filter.value = WordFilter.ALL
    }

    fun toggleFavorite(word: Word) = change(word) { repo.setFavorite(word.text, !word.isFavorite) }

    fun toggleKnown(word: Word) {
        val known = !word.isKnown
        // Lấy bộ lọc lúc bấm: nếu đổi bộ lọc trong lúc đang ghi thì vẫn quyết định theo màn người dùng đã thấy.
        val filterAtClick = filter.value
        viewModelScope.launch {
            if (!repo.setKnown(word.text, known)) {
                message.value = SavedMessage.ChangeFailed(word.text)
                return@launch
            }
            // Ở bộ lọc Chưa nhớ / Đã biết, từ vừa đổi rời khỏi danh sách ngay: báo kèm Hoàn tác.
            if (filterAtClick == WordFilter.LEARNING || filterAtClick == WordFilter.KNOWN) {
                message.value = SavedMessage.KnownChanged(word.text, known)
            }
        }
    }

    /** Hoàn tác lần đổi trạng thái học vừa báo bằng [SavedMessage.KnownChanged]. */
    fun undoKnown(change: SavedMessage.KnownChanged) {
        viewModelScope.launch {
            if (!repo.setKnown(change.word, !change.known)) message.value = SavedMessage.ChangeFailed(change.word)
        }
    }

    fun delete(word: Word) {
        viewModelScope.launch {
            message.value = if (repo.delete(word.text)) {
                SavedMessage.Deleted(word.text)
            } else {
                SavedMessage.DeleteFailed(word.text)
            }
        }
    }

    /** Sửa nghĩa / ví dụ. Nghĩa trống bị từ chối ở repository (UI cũng chặn nút Lưu). */
    fun update(word: Word, definition: String, example: String) {
        viewModelScope.launch {
            message.value = if (repo.update(word.text, definition, example)) {
                SavedMessage.Updated(word.text)
            } else {
                SavedMessage.UpdateFailed(word.text)
            }
        }
    }

    /**
     * Chỉ xóa đúng tin [shown] đã hiện: nếu đã có tin mới thay chỗ (effect cũ bị hủy rồi mới chạy
     * finally) thì giữ tin mới để snackbar của nó vẫn hiện.
     */
    fun onMessageShown(shown: SavedMessage) {
        message.compareAndSet(shown, null)
    }

    private fun change(word: Word, action: suspend () -> Boolean) {
        viewModelScope.launch {
            if (!action()) message.value = SavedMessage.ChangeFailed(word.text)
        }
    }
}
