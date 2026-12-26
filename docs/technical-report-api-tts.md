# Báo cáo kỹ thuật: tra từ qua API và phát âm (TV1)

Phần của TV1 trong Vocabulary Builder: tra từ bằng Free Dictionary API, phát âm, xử lý lỗi và dữ liệu offline.
Số liệu thử API và bảng kiểm thử chi tiết ở [api-verification.md](api-verification.md).

## 1. Mục tiêu

- Người dùng gõ một từ tiếng Anh và xem phiên âm, nghĩa, ví dụ.
- Nghe phát âm của từ.
- Mất mạng, từ không tồn tại hay máy chủ lỗi đều không làm app đứng hoặc crash, và người dùng được báo rõ.
- Từ đã lưu vẫn xem lại được khi không có mạng.

## 2. Chọn nguồn dữ liệu

Dùng Free Dictionary API (`https://api.dictionaryapi.dev/`): miễn phí, không cần khóa, trả cả phiên âm, nghĩa theo từ loại và ví dụ.
Khi thử, API có các đặc điểm ảnh hưởng thiết kế (số liệu ở api-verification.md):

- Từ không tồn tại trả HTTP 404 kèm body là một object, không phải mảng.
- Phiên âm có thể thiếu ở cấp ngoài; trong `phonetics` có phần tử chỉ có `audio` mà không có `text`.
- Trường `audio` có thể rỗng.
- Một từ có thể có nhiều nhóm nghĩa, kể cả lặp từ loại.
- API chỉ tra từng từ, không trả danh sách theo trang.

## 3. Kiến trúc

```
DictionaryApi (Retrofit) -> DictionaryEntryDto -> toWordDetail() -> WordDetail
        |
DictionaryRepositoryImpl.lookup(word): LookupResult
        |
CachedDictionaryRepository (bộ đệm Room)
        |
WordDetailViewModel (LookupState) -> WordDetailScreen
```

- **Retrofit + OkHttp + Gson** gọi `GET api/v2/entries/en/{word}` bằng hàm `suspend`.
- **DTO riêng, model domain riêng.** Mapper gộp các entry của cùng một từ, bỏ định nghĩa trống và lấy phiên âm đầu tiên có chữ. Tầng UI chỉ biết `WordDetail`.
- **Lỗi là dữ liệu, không phải exception.** `lookup` trả `LookupResult.Found` hoặc `LookupResult.Failed(LookupError)`; `LookupError` gồm `NotFound`, `Network`, `Server(code)`, `Unknown`. UI tự chọn câu chữ trong `strings.xml`, nên tầng dữ liệu không chứa chuỗi hiển thị.
- **Phản hồi không đọc được** (không phải JSON hoặc bị cắt) là `Unknown`, không phải `Network`, dù thư viện ném ra `IOException`.
- **Hủy coroutine được tôn trọng:** `CancellationException` được ném lại, không bị nuốt thành lỗi.
- **Timeout rõ ràng:** connect 10 giây, read 15 giây, tổng 20 giây, để mạng treo thành `Network` thay vì chờ vô hạn.
- **Gợi ý khi gõ** lấy từ Datamuse (`https://api.datamuse.com/sug`), tối đa 8 từ; gọi lỗi thì chỉ không có gợi ý, không ảnh hưởng tra từ.
- **ViewModel** giữ trạng thái `Loading`, `Success`, `Error`, có `retry()`, và tránh chạy hai lần tra cùng lúc bằng cách hủy job cũ.

## 4. Phát âm

Dùng Android `TextToSpeech` (giọng Anh-Mỹ hoặc Anh-Anh và tốc độ đọc chọn ở màn Cài đặt) qua `TtsManager`, giao diện `Speaker` để UI và test dùng bản giả.
Không dùng file `audio` của API vì có thể rỗng và cần mạng; TTS chạy được offline nếu máy đã có giọng.

Các tình huống `TtsManager` xử lý:

- Engine khởi tạo bất đồng bộ: nếu bấm loa trước khi xong thì giữ từ cuối cùng và phát khi sẵn sàng.
- Máy thiếu giọng Anh-Anh: đọc bằng giọng Anh-Mỹ.
- Máy không có engine hoặc không đọc được tiếng Anh: ghi log, không crash; trạng thái được báo cho giao diện (quiz nghe hiện thông báo và nút Thử lại).
- Đọc bị lỗi giữa chừng (giọng chưa tải xong): chuyển sang trạng thái không dùng được, lần sau thử lại.
- `speak` chạy trên UI thread còn `onInit` có thể chạy ở thread khác, nên trạng thái được bảo vệ bằng khóa.
- Sau `shutdown` mọi yêu cầu bị bỏ qua.

## 5. Dữ liệu offline

Mỗi lần tra thành công, `CachedDictionaryRepository` lưu kết quả đầy đủ vào Room (tối đa 200 từ). Tra lại khi mất mạng hoặc máy chủ lỗi thì trả bản đã lưu đệm; `NotFound` không lấy từ đệm. Lỗi đọc/ghi đệm chỉ ghi log.

Từ đã lưu vào sổ cũng nằm trong Room. Khi không có bản đệm và tra từ lỗi `Network`, `Server` hoặc `Unknown` mà từ đã lưu, `WordDetailViewModel` hiện bản đã lưu thay vì báo lỗi.
`NotFound` giữ nguyên vì API đã xác nhận từ không có. Bản trong sổ chỉ có một nghĩa, nên ngắn hơn bản tra từ mạng. Từ chưa từng tra vẫn cần mạng.

## 6. Kiểm thử

Test tự động (`./gradlew :app:testDebugUnitTest`):

- `DictionaryRepositoryImplTest`: từ hợp lệ, từ rỗng, mảng rỗng, 404, lỗi HTTP khác, mất mạng, timeout, JSON hỏng (kể cả qua Retrofit + Gson thật), hủy coroutine.
- `CachedDictionaryRepositoryTest`: ghi đệm và trả bản đệm khi tra lỗi.
- `DictionaryMapperTest` và `DictionaryFixturesTest`: mapper trên dữ liệu dựng tay và trên phản hồi thật.
- `WordDetailViewModelTest`: tải, lỗi, thử lại, lưu/bỏ lưu, dữ liệu local khi offline (từ đã lưu hiện bản local, từ chưa lưu vẫn báo lỗi, bản offline không ghi vào lịch sử tra).
- `TtsManagerTest` (Robolectric): từ chờ, engine lỗi, shutdown, phục hồi khi có giọng.

Chưa kiểm thử tự động: âm thanh thật và hành vi trên thiết bị. Phần này làm theo checklist ở api-verification.md; kết quả chưa được ghi lại.

## 7. Hạn chế và hướng phát triển

- Từ đã lưu chỉ giữ một nghĩa; muốn xem đủ nghĩa khi offline cần lưu toàn bộ `WordDetail`.
- Bộ đệm chỉ dùng khi tra lỗi; có mạng thì luôn gọi lại API.
- Màn Chi tiết chưa báo "đang xem bản đã lưu (offline)".
- Chỉ hỗ trợ tiếng Anh; API có nhiều ngôn ngữ nhưng app cố định `en`.
- Phát âm phụ thuộc giọng tiếng Anh cài trên máy.
