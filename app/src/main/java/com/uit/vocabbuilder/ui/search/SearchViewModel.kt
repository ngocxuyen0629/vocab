package com.uit.vocabbuilder.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Lịch sử tra trên màn Tra từ. Việc **ghi** lịch sử nằm ở WordDetailViewModel (khi tra thành công),
 * nên ở đây chỉ hiển thị, xóa một dòng và xóa tất cả.
 */
class SearchViewModel(private val repo: SearchHistoryRepository) : ViewModel() {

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
    }
}
