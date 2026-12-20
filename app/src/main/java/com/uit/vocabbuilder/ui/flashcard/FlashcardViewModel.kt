package com.uit.vocabbuilder.ui.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordFilter
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Trạng thái màn Thẻ lật, loại trừ nhau. */
sealed interface FlashcardState {
    data object Loading : FlashcardState

    /** Không có từ nào khớp bộ lọc của lượt học (sổ trống, hoặc không còn từ chưa nhớ). */
    data class Empty(val filter: WordFilter) : FlashcardState

    data class Studying(
        val cards: List<Word>,
        val index: Int = 0,
        val flipped: Boolean = false,
        val known: Int = 0,
        val learning: Int = 0,
        /** Đang ghi trạng thái của thẻ hiện tại: khóa 2 nút để không bấm 2 lần. */
        val saving: Boolean = false,
        /** true: các thẻ là từ đã đến hạn ôn; false: chưa có từ nào đến hạn nên học thêm ngẫu nhiên. */
        val scheduled: Boolean = false,
    ) : FlashcardState {
        val card: Word get() = cards[index]
    }

    data class Finished(val known: Int, val learning: Int) : FlashcardState
}

/**
 * Một lượt Thẻ lật: lật thẻ rồi đánh dấu "đã biết" / "chưa nhớ"; mỗi lần đánh dấu được lưu ngay
 * vào sổ từ cùng lịch ôn kế tiếp ([SavedWordRepository.review]).
 *
 * Lượt đầu tiên (và "Học lại") ưu tiên từ đã đến hạn ôn ([SavedWordRepository.dueWords]); không có từ nào
 * đến hạn thì học thêm tối đa [SESSION_SIZE] từ ngẫu nhiên ([SavedWordRepository.studyWords]).
 */
class FlashcardViewModel(
    private val repo: SavedWordRepository,
    private val streak: StudyStreak = StudyStreak.None,
) : ViewModel() {

    private val _state = MutableStateFlow<FlashcardState>(FlashcardState.Loading)
    val state: StateFlow<FlashcardState> = _state.asStateFlow()

    private val _saveFailed = MutableStateFlow(false)

    /** Lần đánh dấu gần nhất không lưu được (UI báo một lần rồi gọi [onSaveFailedShown]). */
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    init {
        start(WordFilter.ALL)
    }

    /** Bắt đầu lượt mới với [filter] (Học lại: ALL, Ôn từ chưa nhớ: LEARNING). */
    fun start(filter: WordFilter) {
        _state.value = FlashcardState.Loading
        viewModelScope.launch {
            // Chỉ "Học lại" cả sổ mới theo lịch; "Ôn từ chưa nhớ" giữ nguyên là bộ lọc theo trạng thái.
            val due = if (filter == WordFilter.ALL) repo.dueWords(SESSION_SIZE) else emptyList()
            val cards = due.ifEmpty { repo.studyWords(filter, SESSION_SIZE) }
            _state.value = if (cards.isEmpty()) {
                FlashcardState.Empty(filter)
            } else {
                FlashcardState.Studying(cards, scheduled = due.isNotEmpty())
            }
        }
    }

    /**
     * Màn trống thì tải lại khi quay về tab: ViewModel của tab được giữ khi chuyển tab, nên sau khi
     * người dùng đi lưu thêm từ thì không có gì khác gọi lại [start].
     */
    fun refreshIfEmpty() {
        val current = _state.value
        if (current is FlashcardState.Empty) start(current.filter)
    }

    fun flip() = _state.update { if (it is FlashcardState.Studying) it.copy(flipped = !it.flipped) else it }

    /** Lưu trạng thái của thẻ hiện tại rồi sang thẻ kế; hết thẻ thì chuyển sang tổng kết. */
    fun mark(known: Boolean) {
        val current = _state.value as? FlashcardState.Studying ?: return
        if (current.saving) return
        _state.value = current.copy(saving = true)
        viewModelScope.launch {
            // Không lưu được thì vẫn đi tiếp để không kẹt lượt học, nhưng báo cho người dùng biết.
            if (!repo.review(current.card.text, known)) _saveFailed.value = true else streak.recordStudy()
            val known2 = current.known + if (known) 1 else 0
            val learning2 = current.learning + if (known) 0 else 1
            val next = current.index + 1
            _state.value = if (next < current.cards.size) {
                current.copy(index = next, flipped = false, known = known2, learning = learning2, saving = false)
            } else {
                FlashcardState.Finished(known2, learning2)
            }
        }
    }

    fun onSaveFailedShown() {
        _saveFailed.value = false
    }

    companion object {
        const val SESSION_SIZE = 20
    }
}
