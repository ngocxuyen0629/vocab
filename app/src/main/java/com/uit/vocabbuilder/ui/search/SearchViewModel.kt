package com.uit.vocabbuilder.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.data.mapper.toSavedWord
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.data.repository.WordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val entry: DictionaryEntryDto? = null,
    val error: String? = null,
    val saved: Boolean = false,
)

class SearchViewModel(private val repo: WordRepository) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    fun onQueryChange(q: String) = _state.update { it.copy(query = q) }

    fun search() {
        val q = _state.value.query.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, entry = null) }
            repo.lookup(q)
                .onSuccess { e ->
                    val saved = repo.isSaved(e.word)
                    _state.update { it.copy(loading = false, entry = e, saved = saved) }
                }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun save() {
        val word = _state.value.entry?.toSavedWord() ?: return
        viewModelScope.launch {
            repo.save(word)
            _state.update { it.copy(saved = true) }
        }
    }
}
