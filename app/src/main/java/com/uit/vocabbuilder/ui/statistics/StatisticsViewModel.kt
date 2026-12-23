package com.uit.vocabbuilder.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.StudyProgress
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordQuizStats
import com.uit.vocabbuilder.domain.repository.ProgressRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatisticsUiState(
    val loading: Boolean = true,
    val counts: WordCounts = WordCounts(),
    val stats: QuizStats = QuizStats(),
    val weakWords: List<WordQuizStats> = emptyList(),
    /** Mới nhất trước (thứ tự của [QuizRepository.sessions]). */
    val sessions: List<QuizSession> = emptyList(),
    val progress: StudyProgress = StudyProgress(),
    /** Số ngày học liên tiếp. */
    val streakDays: Int = 0,
) {
    /** Tỉ lệ từ đã biết trong sổ, 0..1. */
    val knownRatio: Float get() = if (counts.total == 0) 0f else counts.known.toFloat() / counts.total
}

/** Tab Thống kê (#18): sổ từ, tổng hợp trắc nghiệm, từ hay sai và lịch sử bài làm; tự cập nhật theo DB. */
class StatisticsViewModel(
    saved: SavedWordRepository,
    private val quiz: QuizRepository,
    progress: ProgressRepository,
    private val streak: StudyStreak = StudyStreak.None,
) : ViewModel() {

    private val streakDays = MutableStateFlow(streak.current())

    val state: StateFlow<StatisticsUiState> =
        combine(saved.counts, quiz.stats, quiz.weakWords(WEAK_WORDS), quiz.sessions) { counts, stats, weak, sessions ->
            StatisticsUiState(loading = false, counts = counts, stats = stats, weakWords = weak, sessions = sessions)
        }.combine(progress.progress) { state, p -> state.copy(progress = p) }
            .combine(streakDays) { state, days -> state.copy(streakDays = days) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    /** Chuỗi ngày không nằm trong DB nên không tự báo thay đổi: đọc lại mỗi khi màn hiện ra. */
    fun refreshStreak() {
        streakDays.value = streak.current()
    }

    fun clearHistory() {
        viewModelScope.launch { quiz.clearHistory() }
    }

    companion object {
        const val WEAK_WORDS = 5
    }
}

/** Trạng thái màn xem lại một bài đã làm. */
sealed interface SessionDetailState {
    data object Loading : SessionDetailState

    /** Bài đã bị xóa (vd. vừa xóa lịch sử). */
    data object Missing : SessionDetailState
    data class Loaded(val detail: QuizSessionDetail) : SessionDetailState
}

class QuizSessionViewModel(sessionId: Long, quiz: QuizRepository) : ViewModel() {
    val state: StateFlow<SessionDetailState> = quiz.sessionDetail(sessionId)
        .map { if (it == null) SessionDetailState.Missing else SessionDetailState.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionDetailState.Loading)
}
