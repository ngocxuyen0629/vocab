package com.uit.vocabbuilder.ui.saved.demo

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.uit.vocabbuilder.data.local.entity.SavedWord
import kotlinx.coroutines.delay
import java.io.IOException

/**
 * Nguồn giả cho demo Paging: Room đọc quá nhanh (không kịp thấy vòng xoay) và gần như không
 * bao giờ lỗi, nên nguồn này trễ [delayMs] mỗi trang và báo lỗi MỘT lần khi tải trang [failAtPage].
 *
 * - Key là vị trí dòng bắt đầu (offset), không phải số trang: lần tải đầu có thể lớn hơn
 *   [pageSize] (initialLoadSize) mà các trang sau vẫn không trùng dòng, không trùng id.
 * - Cờ "đã lỗi" nằm trong từng instance: retry() gọi lại load() trên cùng instance nên lần sau
 *   tải được; bật lại "Nguồn chậm" tạo instance mới nên lần tập sau vẫn thấy lỗi.
 */
class SlowDemoPagingSource(
    private val pageSize: Int,
    private val total: Int = TOTAL,
    private val failAtPage: Int = 3,
    private val delayMs: Long = 800,
) : PagingSource<Int, SavedWord>() {

    private var failedOnce = false

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SavedWord> {
        val offset = params.key ?: 0
        delay(delayMs) // giả lập mạng chậm

        val page = offset / pageSize + 1 // trang tính từ 1, để nói trên lớp là "trang 3"
        if (page == failAtPage && !failedOnce) {
            failedOnce = true
            return LoadResult.Error(IOException("Mất kết nối (giả lập)"))
        }

        val end = minOf(offset + params.loadSize, total)
        val data = (offset until end).map { i ->
            val n = i + 1
            // id âm để không bao giờ trùng id của từ thật trong Room.
            SavedWord(id = -n.toLong(), word = "word$n", definition = "Định nghĩa mẫu $n")
        }
        return LoadResult.Page(
            data = data,
            prevKey = null, // chỉ cuộn xuống
            nextKey = if (end >= total) null else end,
        )
    }

    // Làm mới thì tải lại từ đầu; nguồn giả không đổi dữ liệu nên không cần giữ vị trí.
    override fun getRefreshKey(state: PagingState<Int, SavedWord>): Int? = null

    companion object {
        const val TOTAL = 1_000
    }
}
