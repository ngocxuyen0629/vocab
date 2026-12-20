package com.uit.vocabbuilder.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.domain.study.WordOfDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Phần "hôm nay" của màn Tra từ. */
data class HomeHighlights(val wordOfDay: String, val streakDays: Int)

/**
 * Lịch sử tra trên màn Tra từ. Việc **ghi** lịch sử nằm ở WordDetailViewModel (khi tra thành công),
 * nên ở đây chỉ hiển thị, xóa một dòng và xóa tất cả.
 */
class SearchViewModel(
    private val repo: SearchHistoryRepository,
    private val suggestionRepo: WordSuggestionRepository,
    private val streak: StudyStreak = StudyStreak.None,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _highlights = MutableStateFlow(computeHighlights())

    /** Từ của ngày và chuỗi ngày học; gọi [refresh] khi màn hiện lại vì cả hai đổi theo ngày. */
    val highlights: StateFlow<HomeHighlights> = _highlights

    fun refresh() {
        _highlights.value = computeHighlights()
    }

    private fun computeHighlights() = HomeHighlights(WordOfDay.forTime(now()), streak.current())

    private val query = MutableStateFlow("")

    /** Gợi ý theo chữ đang gõ; chờ [SUGGEST_DEBOUNCE_MS] sau lần gõ cuối để không gọi API mỗi phím. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<List<String>> = query
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce(SUGGEST_DEBOUNCE_MS)
        .mapLatest { suggestionRepo.suggest(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(text: String) {
        query.value = text
    }

    val history: StateFlow<List<SearchRecord>> =
        repo.recent(HISTORY_LIMIT).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(text: String) {
        viewModelScope.launch { repo.delete(text) }
    }

    fun clear() {
        viewModelScope.launch { repo.clear() }
    }

    companion object {
        /** Số dòng hiện trên màn; DB giữ nhiều hơn (SearchHistoryRepositoryImpl.MAX_ENTRIES). */
        const val HISTORY_LIMIT = 20
        const val SUGGEST_DEBOUNCE_MS = 250L
    }
}
