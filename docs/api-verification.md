# Kiểm chứng Free Dictionary API và phát âm (issue #3, #19)

Tài liệu này ghi kết quả thử API, cách code xử lý từng tình huống và phần kiểm thử, làm nguồn cho báo cáo kỹ thuật.
Phản hồi thật nằm ở `app/src/test/resources/dictionary/` và được dùng trong `DictionaryFixturesTest`.

## 1. API

`GET https://api.dictionaryapi.dev/api/v2/entries/en/{word}`, không cần khóa. Lấy mẫu ngày 24/11/2026.

| Tình huống | Từ thử | Kết quả | File mẫu |
|---|---|---|---|
| Từ hợp lệ | `hello` | HTTP 200, mảng 1 phần tử, 3 nhóm nghĩa (noun, verb, interjection) | `hello.json` |
| Từ nhiều nghĩa | `run` | HTTP 200, 4 nhóm nghĩa, nhóm noun 23 định nghĩa, verb 34 định nghĩa | `run.json` |
| Từ không tồn tại | `asdfghjkl` | HTTP 404, body là **object** `{title, message, resolution}`, không phải mảng | `not-found.json` |

Điểm cần lưu ý khi thiết kế model:

- Trường `phonetic` ở cấp ngoài có thể không có (`hello`). Phiên âm nằm trong `phonetics[].text`, và phần tử đầu tiên có thể thiếu `text` (chỉ có `audio`). Mapper lấy phần tử đầu tiên có `text`.
- `phonetics[].audio` có thể là chuỗi rỗng. App **không dùng** file audio của API mà phát âm bằng Android `TextToSpeech`, nên không phụ thuộc mạng khi phát âm.
- Cùng một từ loại có thể xuất hiện ở nhiều nhóm nghĩa (`run` có hai nhóm `verb`). Mapper gộp các entry và loại định nghĩa trống.
- Với 404, body không parse được thành mảng (có test). Vì vậy `DictionaryRepositoryImpl` bắt `HttpException` 404 trước bước parse và trả `LookupError.NotFound`.

## 2. Xử lý lỗi trong code

`DictionaryRepositoryImpl.lookup` không ném exception ra ngoài, mọi lỗi đổi thành `LookupResult.Failed(LookupError)`:

| Nguyên nhân | `LookupError` |
|---|---|
| Từ rỗng, mảng rỗng, HTTP 404 | `NotFound` |
| `IOException` (mất mạng, DNS), timeout | `Network` |
| HTTP lỗi khác | `Server(code)` |
| JSON sai định dạng, lỗi khác | `Unknown` |
| Coroutine bị hủy | ném lại `CancellationException` |

Timeout cấu hình trong `VocabApp`: connect 10 giây, read 15 giây, toàn bộ cuộc gọi 20 giây.

Khi `WordDetailViewModel` nhận lỗi khác `NotFound` mà từ đã lưu trong Room, màn Chi tiết hiện bản đã lưu (xem PR #36).

## 3. Kiểm thử

| Nội dung | Test | Cách chạy |
|---|---|---|
| Từ hợp lệ, không tồn tại (rỗng/404), offline (`IOException`), timeout, JSON hỏng, hủy coroutine | `DictionaryRepositoryImplTest` | tự động |
| Mapper trên phản hồi thật (`hello`, `run`, body 404) | `DictionaryFixturesTest` | tự động |
| Chi tiết từ: tải, lỗi, thử lại, lưu/bỏ lưu, dữ liệu local khi offline | `WordDetailViewModelTest` | tự động |
| `TtsManager`: từ chờ khi engine chưa sẵn sàng, engine lỗi, shutdown, phục hồi khi có giọng en-US | `TtsManagerTest` | tự động (Robolectric) |
| Phát âm thật trên máy | checklist dưới | thủ công |

Lệnh: `./gradlew :app:testDebugUnitTest`.

### Checklist thủ công (chưa thực hiện)

Unit test chỉ kiểm tra logic gọi `TextToSpeech`, không nghe được âm thanh. Cần thử trên máy thật hoặc emulator:

- [ ] Bấm loa ở màn Chi tiết, nghe đọc đúng từ
- [ ] Bấm loa ở Flashcard, Danh sách đã lưu, Quiz
- [ ] Bấm liên tục nhiều từ nhanh, chỉ đọc từ cuối
- [ ] Lần bấm đầu ngay sau khi mở app (engine còn đang khởi tạo) vẫn đọc được
- [ ] Máy chưa cài giọng tiếng Anh: app không crash
- [ ] Tắt mạng: tra từ mới báo lỗi mạng và có nút thử lại
- [ ] Tắt mạng: mở từ đã lưu từ danh sách vẫn hiện dữ liệu local
- [ ] Từ không tồn tại (ví dụ `asdfghjkl`): hiện thông báo không tìm thấy

## 4. Gợi ý nội dung báo cáo kỹ thuật

1. Chọn Free Dictionary API (miễn phí, không khóa, có phiên âm và ví dụ) và các giới hạn đã gặp ở mục 1.
2. Kiến trúc lớp: `DictionaryApi` (Retrofit) → DTO → mapper → `DictionaryRepository` → `WordDetailViewModel` → UI; lỗi được mô hình hóa bằng `LookupError` thay vì exception.
3. Quyết định dùng `TextToSpeech` thay cho audio của API, lý do: audio có thể rỗng, và TTS dùng được offline.
4. Chiến lược offline: chỉ từ đã lưu mới xem lại được khi mất mạng; từ chưa lưu cần mạng.
5. Kiểm thử: các test ở mục 3 và phần chưa kiểm thử tự động (âm thanh thật).
