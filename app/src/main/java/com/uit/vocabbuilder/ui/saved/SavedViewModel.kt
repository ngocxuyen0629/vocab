package com.uit.vocabbuilder.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.repository.WordRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Dùng chung cho màn Đã lưu, Thẻ lật và Trắc nghiệm. */
class SavedViewModel(private val repo: WordRepository) : ViewModel() {
    val words: StateFlow<List<SavedWord>> =
        repo.savedWords.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(word: SavedWord) {
        viewModelScope.launch { repo.delete(word) }
    }
}
