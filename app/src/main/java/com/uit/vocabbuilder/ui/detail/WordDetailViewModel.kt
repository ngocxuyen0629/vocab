package com.uit.vocabbuilder.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Trạng thái tra từ, loại trừ nhau. */
sealed interface LookupState {
    data object Loading : LookupState
    data class Success(val detail: WordDetail) : LookupState
    data class Error(val error: LookupError) : LookupState
}

/** Thông báo một lần (snackbar) sau khi bấm Lưu / Bỏ lưu. */
sealed interface DetailMessage {
    val word: String

    data class Saved(override val word: String) : DetailMessage
    data class AlreadySaved(override val word: String) : DetailMessage
    data class Removed(override val word: String) : DetailMessage
    data class SaveFailed(override val word: String) : DetailMessage
    data class RemoveFailed(override val word: String) : DetailMessage
}

data class WordDetailUiState(
    val query: String,
    val lookup: LookupState = LookupState.Loading,
    val isSaved: Boolean = false,
    val saving: Boolean = false,
    val message: DetailMessage? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WordDetailViewModel(
    private val query: String,
    private val dictionary: DictionaryRepository,
    private val savedWords: SavedWordRepository,
) : ViewModel() {

    private val content = MutableStateFlow(WordDetailUiState(query = query))

    /** Từ dùng để kiểm tra "đã lưu": từ người dùng gõ, đổi sang từ API trả về khi tra xong. */
    private val savedKey = MutableStateFlow(query)

    val state: StateFlow<WordDetailUiState> =
        combine(content, savedKey.flatMapLatest { savedWords.isSaved(it) }) { s, saved ->
            s.copy(isSaved = saved)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), content.value)

    private var lookupJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        lookupJob?.cancel()
        lookupJob = viewModelScope.launch {
            content.update { it.copy(lookup = LookupState.Loading) }
            val lookup = when (val result = dictionary.lookup(query)) {
                is LookupResult.Found -> {
                    savedKey.value = result.detail.text
                    LookupState.Success(result.detail)
                }
                is LookupResult.Failed -> offlineFallback(result.error)
            }
            content.update { it.copy(lookup = lookup) }
        }
    }

    /**
     * Lỗi mạng/máy chủ mà từ đã lưu trong Room thì hiện dữ liệu local thay vì báo lỗi.
     * "Không tìm thấy" giữ nguyên: API đã xác nhận từ này không có.
     */
    private suspend fun offlineFallback(error: LookupError): LookupState {
        if (error == LookupError.NotFound) return LookupState.Error(error)
        val saved = savedWords.findSaved(query) ?: return LookupState.Error(error)
        savedKey.value = saved.text
        return LookupState.Success(saved)
    }

    /** Lưu nếu chưa lưu, bỏ lưu nếu đã lưu. */
    fun toggleSave() {
        val detail = (content.value.lookup as? LookupState.Success)?.detail ?: return
        if (content.value.saving) return
        val wasSaved = state.value.isSaved
        content.update { it.copy(saving = true) }
        viewModelScope.launch {
            val message = if (wasSaved) {
                if (savedWords.delete(detail.text)) {
                    DetailMessage.Removed(detail.text)
                } else {
                    DetailMessage.RemoveFailed(detail.text)
                }
            } else {
                when (savedWords.save(detail)) {
                    SaveResult.Saved -> DetailMessage.Saved(detail.text)
                    SaveResult.AlreadyExists -> DetailMessage.AlreadySaved(detail.text)
                    SaveResult.Failed -> DetailMessage.SaveFailed(detail.text)
                }
            }
            content.update { it.copy(saving = false, message = message) }
        }
    }

    fun onMessageShown() = content.update { it.copy(message = null) }
}
