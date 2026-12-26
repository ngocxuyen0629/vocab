# Kiểm chứng Free Dictionary API và phát âm (issue #3, #19)

Tài liệu này ghi kết quả thử API, cách code xử lý từng tình huống và phần kiểm thử, làm nguồn cho báo cáo kỹ thuật.
Phản hồi thật nằm ở `app/src/test/resources/dictionary/` và được dùng trong `DictionaryFixturesTest`.

## 1. API

`GET https://api.dictionaryapi.dev/api/v2/entries/en/{word}`, không cần khóa. Lấy mẫu ngày 24/11/2026; gọi lại ngày 26/12/2026, mã HTTP không đổi (`hello` 200, `run` 200, `asdfghjkl` 404).

| Tình huống | Từ thử | Kết quả | File mẫu |
|---|---|---|---|
| Từ hợp lệ | `hello` | HTTP 200, mảng 1 phần tử, 3 nhóm nghĩa (noun, verb, interjection) | `hello.json` |
| Từ nhiều nghĩa | `run` | HTTP 200, 4 nhóm nghĩa, nhóm noun 23 định nghĩa, verb 34 định nghĩa | `run.json` |
| Từ không tồn tại | `asdfghjkl` | HTTP 404, body là **object** `{title, message, resolution}`, không phải mảng | `not-found.json` |

Điểm cần lưu ý khi thiết kế model:

- Trường `phonetic` ở cấp ngoài có thể không có (`hello`). Phiên âm nằm trong `phonetics[].text`, và phần tử đầu tiên có thể thiếu `text` (chỉ có `audio`). Mapper lấy phần tử đầu tiên có `text`.
- `phonetics[].audio` có thể là chuỗi rỗng. App **không dùng** file audio của API mà phát âm bằng Android `TextToSpeech`, nên không phụ thuộc mạng khi phát âm.
- Cùng một từ loại có thể xuất hiện ở nhiều nhóm nghĩa (`run` có hai nhóm `verb`). `toWordDetail` chỉ nối các nhóm nghĩa của mọi entry và loại định nghĩa trống, không gộp theo từ loại: `run` ra `verb, noun, verb, adjective` (hai mục verb trên màn Chi tiết).
- Với 404, body là một object chứ không phải mảng (có test ghi lại dạng body). Retrofit ném `HttpException` cho mọi mã khác 2xx mà không chạy converter, nên `DictionaryRepositoryImpl` bắt 404 và trả `LookupError.NotFound` bất kể body parse được hay không.

## 2. Xử lý lỗi trong code

`DictionaryRepositoryImpl.lookup` không ném exception ra ngoài, mọi lỗi đổi thành `LookupResult.Failed(LookupError)`:

| Nguyên nhân | `LookupError` |
|---|---|
| Từ rỗng, mảng rỗng, HTTP 404 | `NotFound` |
| `IOException` (mất mạng, DNS), timeout | `Network` |
| HTTP lỗi khác | `Server(code)` |
| Phản hồi không đọc được: không phải JSON hoặc bị cắt (`MalformedJsonException`, `EOFException`) | `Unknown` |
| Lỗi khác | `Unknown` |
| Coroutine bị hủy | ném lại `CancellationException` |

Timeout cấu hình trong `VocabApp`: connect 10 giây, read 15 giây, toàn bộ cuộc gọi 20 giây.

Khi tra lỗi `Network`/`Server`/`Unknown` mà từ đã lưu, `WordDetailViewModel.offlineFallback` hiện bản đã lưu trong Room; `NotFound` giữ nguyên lỗi.

`MalformedJsonException` và `EOFException` đều là `IOException` nên phải bắt trước nhánh mất mạng; máy chủ hoặc proxy trả về không phải JSON nhờ đó không còn bị báo là lỗi mạng. Trang đăng nhập wifi thường vẫn ra `Network`, vì API dùng HTTPS nên lỗi ở bước chứng chỉ.

## 3. Kiểm thử

| Nội dung | Test | Cách chạy |
|---|---|---|
| Từ hợp lệ, không tồn tại (rỗng/404), offline (`IOException`), timeout, JSON hỏng (kể cả qua Retrofit + Gson thật), hủy coroutine | `DictionaryRepositoryImplTest` | tự động |
| Mapper trên phản hồi thật (`hello`, `run`) và dạng body 404 (chỉ để ghi lại, không đi qua code app) | `DictionaryFixturesTest` | tự động |
| Chi tiết từ: tải, lỗi, thử lại, lưu/bỏ lưu (gồm dữ liệu local khi offline) | `WordDetailViewModelTest` | tự động |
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

## 4. Báo cáo kỹ thuật

Bản đầy đủ ở [technical-report-api-tts.md](technical-report-api-tts.md).
