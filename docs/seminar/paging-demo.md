# Seminar Paging 3 — Phần 4: Giao diện và demo (qthinh1006)

6 phút: khoảng 2 phút slide và 4 phút demo. Chạy bản **debug** từ nhánh `demo/paging-seminar`
(bản debug tự seed 1.000 từ `word1..word1000` lần đầu mở app).

## Kịch bản demo 5 bước (~4 phút)

Chuẩn bị: **xóa dữ liệu app trước mỗi lần tập** (Settings → Apps → Vocab Builder → Clear storage,
hoặc `adb shell pm clear com.uit.vocabbuilder`) rồi mở lại app, để bảng chỉ có 1.000 từ seed. Bộ đếm
đếm cả bảng `saved_words`, nên máy đã lưu vài từ thật sẽ ra `1012 / 1012` thay vì `1000 / 1000`.
Sau đó mở tab **Đã lưu**, tắt "Nguồn chậm". Bộ đếm "Đã tải X / tổng"
ở đầu màn hình là thứ cần chỉ cho lớp ở mọi bước.

| # | Làm gì | Lớp thấy gì | Câu nói |
|---|--------|-------------|---------|
| 1 | Bấm chip **Tải hết** | Bộ đếm `Đã tải 1000 / 1000 từ` ngay lập tức | "Bản cũ `observeAll()` đọc cả bảng vào RAM, dù màn hình chỉ vẽ khoảng 10 dòng." |
| 2 | Bấm chip **Paging 3** | Bộ đếm `Đã tải 60 / 1000 từ` | "Paging chỉ đọc trang đầu: mặc định 3 × pageSize = 60 từ." |
| 3 | Cuộn xuống từ từ | Bộ đếm tăng 80, 100, 120… | "Còn 10 dòng nữa tới cuối (`prefetchDistance`) là Pager tự tải trang kế 20 từ." |
| 4 | Bật **Nguồn chậm**, cuộn xuống | Vòng xoay ở cuối danh sách mỗi trang; tới **trang 3** hiện "Mất kết nối (giả lập)" và nút **Thử lại**; bấm thì tải tiếp | "Đây là `loadState.append`: Loading rồi Error. `retry()` chỉ tải lại đúng trang lỗi, không tải lại từ đầu." |
| 5 | Tắt Nguồn chậm, bấm **Xóa** ở `word1` | `word1` biến mất, bộ đếm tổng còn 999, danh sách không nháy | "Không có dòng code nào làm mới: Room vô hiệu hoá PagingSource cũ, Pager tạo cái mới." (phần của kvy) |

Mẹo khi tập:
- Muốn thấy lại lỗi ở bước 4: tắt rồi bật lại "Nguồn chậm" (mỗi lần bật là một nguồn mới).
- Xoay màn hình ở bước 3 để cho thấy `cachedIn`: bộ đếm giữ nguyên, không tải lại từ 60.
- Muốn có lại `word1` sau bước 5: mở lại app là seed thêm lại. Seed chỉ kiểm tra `word1`, nên nếu lúc
  tập lỡ xóa từ khác (vd. `word5`) thì phải xóa dữ liệu app (`adb shell pm clear com.uit.vocabbuilder`).
- Nếu tập quá giờ: bỏ bước 1 (nói miệng "bản cũ tải cả 1.000 từ").

## 3 slide

**Slide 1 — `collectAsLazyPagingItems`**
```kotlin
// ViewModel
val pagedWords = repo.savedWordsPaged()
    .cachedIn(viewModelScope)        // xoay màn hình không tải lại

// Composable
val items = vm.pagedWords.collectAsLazyPagingItems()
LazyColumn {
    items(count = items.itemCount, key = items.itemKey { it.id }) { i ->
        items[i]?.let { WordCard(it) }   // đọc items[i] báo Pager biết đang xem tới đâu
    }
}
```
Speaker notes: `LazyPagingItems` vừa là dữ liệu vừa là "cảm biến": khi Compose đọc `items[i]` gần cuối,
Pager biết cần tải trang kế. Vì vậy không cần tự bắt sự kiện cuộn.

**Slide 2 — `LoadState`: refresh và append**
```kotlin
when (val append = items.loadState.append) {
    is LoadState.Loading -> item { LoadingRow() }
    is LoadState.Error   -> item { ErrorRow(append.error.message) { items.retry() } }
    is LoadState.NotLoading -> Unit
}
```
Speaker notes: `refresh` là lần tải đầu / làm mới, `append` là tải thêm ở cuối (`prepend` ở đầu, app này
không dùng). Mẹo: chỉ hiện vòng xoay toàn màn khi `itemCount == 0`; nếu không, mỗi lần xóa một từ, Room
làm mới, màn hình sẽ nháy và mất vị trí cuộn.

**Slide 3 — `retry()` và ảnh chụp demo**
- Ảnh: dòng "Mất kết nối (giả lập)" + nút Thử lại ở cuối danh sách, bộ đếm `Đã tải 40 / 1000 từ`.
- `retry()` gọi lại đúng lần tải lỗi; `refresh()` thì tải lại từ đầu.
- Nguồn chậm (`SlowDemoPagingSource`) chỉ có trên nhánh demo: Room quá nhanh và gần như không lỗi.

## Câu hỏi phần này phải trả lời

| Câu hỏi | Ý chính |
|---|---|
| `cachedIn` để làm gì? | Giữ các trang đã tải trong `viewModelScope`; xoay màn hình hay collect lại không tải lại từ đầu. Đặt **sau** các phép biến đổi (`map`, `flatMapLatest`). |
| Placeholder là gì, vì sao tắt? | Ô trống (`null`) cho dòng chưa tải, giữ đúng chiều dài thanh cuộn. Tắt cho đơn giản, không phải xử lý `null`. |
| Lọc / tìm kiếm trong danh sách phân trang? | Đổi truy vấn theo từ khoá bằng `flatMapLatest { q -> searchPagingSource(q) }` (cùng kiểu demo đổi "Nguồn chậm"); lọc nhẹ thì `PagingData.filter`. |
| Vì sao nguồn chậm dùng offset làm key, không dùng số trang? | Lần tải đầu lấy 3 trang; nếu key là số trang thì trang kế bắt đầu lại từ dòng 21, trùng id và `LazyColumn` crash. |
