package com.uit.vocabbuilder.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.ui.saved.demo.SlowDemoPagingSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Dùng chung cho màn Đã lưu, Thẻ lật và Trắc nghiệm. */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModel(private val repo: WordRepository) : ViewModel() {

    /** Bản cũ: đọc cả bảng thành một List (bước 1 của demo, và cho Thẻ lật / Trắc nghiệm). */
    val words: StateFlow<List<SavedWord>> =
        repo.savedWords.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ----- Demo Paging 3 -----

    /**
     * Bản cũ cho chế độ "Tải hết" của demo: null cho tới khi Room trả lần đầu, để màn hình hiện
     * vòng xoay thay vì nháy "chưa có từ" và bộ đếm 0 lúc vừa bấm chip.
     */
    val allWords: StateFlow<List<SavedWord>?> =
        repo.savedWords.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _paged = MutableStateFlow(true)
    /** true: danh sách phân trang; false: bản cũ tải hết (để so sánh trước / sau). */
    val paged: StateFlow<Boolean> = _paged.asStateFlow()

    private val _slowSource = MutableStateFlow(false)
    /** true: dùng [SlowDemoPagingSource] (có trễ và lỗi một lần) thay cho Room. */
    val slowSource: StateFlow<Boolean> = _slowSource.asStateFlow()

    /**
     * Tổng số từ trong Room, cho bộ đếm "Đã tải X / tổng"; null cho tới khi COUNT trả về, để không
     * hiện "60 / 0" khi danh sách đã có sẵn trang từ cachedIn.
     */
    val totalCount: StateFlow<Int?> =
        repo.savedWordCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Đổi nguồn bằng flatMapLatest rồi cachedIn một lần ở cuối: mỗi lần bật/tắt "Nguồn chậm"
     * thì Pager cũ bị huỷ, các trang đã tải được giữ trong viewModelScope khi xoay màn hình.
     */
    val pagedWords: Flow<PagingData<SavedWord>> =
        _slowSource
            .flatMapLatest { slow -> if (slow) slowPager() else repo.savedWordsPaged() }
            .cachedIn(viewModelScope)

    private fun slowPager(): Flow<PagingData<SavedWord>> =
        Pager(
            config = PagingConfig(
                pageSize = WordRepository.PAGE_SIZE,
                // Lần đầu chỉ tải 1 trang (mặc định là 3 trang) để thấy rõ từng trang trên bộ đếm.
                initialLoadSize = WordRepository.PAGE_SIZE,
                prefetchDistance = 10,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = { SlowDemoPagingSource(pageSize = WordRepository.PAGE_SIZE) },
        ).flow

    fun setPaged(paged: Boolean) {
        _paged.value = paged
    }

    fun setSlowSource(slow: Boolean) {
        _slowSource.value = slow
    }

    fun delete(word: SavedWord) {
        viewModelScope.launch { repo.delete(word) }
    }
}
