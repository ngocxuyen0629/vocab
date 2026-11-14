# Phạm vi, kiến trúc và hợp đồng dữ liệu

> **Trạng thái: ĐỀ XUẤT**, chờ cả nhóm duyệt (issue #2). Mục nào còn dấu `[ ]` ở phần
> "Quyết định cần nhóm chốt" là chưa thống nhất.

## 1. Phạm vi tính năng

Hai việc khác nhau, theo issue #4 (S1), #12 (S3), #15 (S4):

- **Thiết kế** (schema, Entity, DAO, interface Repository): làm **một lần ở Sprint 1 cho cả 4 phần**
  (từ đã lưu, yêu thích, lịch sử tra, phiên quiz), để các module bám vào cùng một hợp đồng.
- **Triển khai tính năng** (UI, logic, truy vấn): làm dần theo sprint.

| Tính năng | Thiết kế hợp đồng/schema | Triển khai |
|-----------|:------------------------:|------------|
| Tra từ qua Free Dictionary API | S1 | Đã có (S2: #6, #7) |
| Phát âm bằng `TextToSpeech` | S1 (`Speaker`) | Đã có (S2: #7) |
| Lưu / xóa từ, xem danh sách (Room) | S1 | Đã có (S2: #8, S3: #11) |
| Đánh dấu yêu thích | S1 | S3 (#12) |
| Lịch sử tra từ | S1 | S3 (#12) |
| Thẻ lật (flashcard) | S1 (dùng `SavedWordRepository`) | Đã có (S4: #16) |
| Trắc nghiệm từ danh sách đã lưu | S1 (dùng `SavedWordRepository`) | Đã có (S4: #17) |
| Lưu phiên quiz, kết quả, thống kê | S1 | S4 (#15, #18) |

**Ngoài phạm vi (không làm trong đồ án):** đăng nhập/tài khoản, đồng bộ đám mây,
dịch nghĩa sang tiếng Việt qua API, chế độ offline cho việc tra từ mới.

## 2. Kiến trúc MVVM

```mermaid
flowchart LR
    UI["UI (Compose)<br/>Screen / Content"] -->|sự kiện| VM["ViewModel<br/>StateFlow của UiState"]
    VM -->|UiState| UI
    VM --> REPO["Repository<br/>(interface)"]
    REPO --> API["Retrofit<br/>DictionaryApi"]
    REPO --> DAO["Room<br/>DAO / Entity"]
```

**Quy tắc phụ thuộc (một chiều, từ trên xuống):**

1. `ui` chỉ biết `ViewModel`; không gọi Repository, DAO hay Retrofit trực tiếp.
2. `ViewModel` chỉ biết **interface** Repository, không biết Room hay Retrofit.
3. Implementation của Repository là nơi duy nhất biết cả API lẫn Room; nó dùng mapper của từng module để đổi DTO/Entity sang model dùng chung.
4. Luồng dữ liệu một chiều: UI gửi sự kiện, ViewModel cập nhật `StateFlow`, UI vẽ lại.
5. **Ngoại lệ duy nhất:** `VocabApp` (composition root, nơi khởi tạo thủ công) được import class implementation trong `data` để lắp các phần lại với nhau. Không nơi nào khác được làm vậy.
6. **TTS:** UI không gọi `TextToSpeech` trực tiếp. `Speaker` (interface nhỏ, nằm trong `domain`) được `TtsManager` cài đặt; Screen/ViewModel chỉ biết `Speaker`, nên Preview và test dùng bản giả được.

**Quy ước UI:**

- Mỗi màn hình tách `XxxScreen(vm)` (lấy state) và `XxxScreenContent(state, onEvent...)` (chỉ vẽ, preview được).
- `UiState` là immutable `data class`; trạng thái loại trừ nhau (đang tải / có dữ liệu / lỗi) dùng `sealed interface`, không dùng 3 cờ rời.
- Mọi coroutine chạy trong `viewModelScope`; thao tác DB/mạng phải bắt lỗi, không để crash (xem mục 4.2 về cách báo lỗi).
- Chuỗi hiển thị nằm trong `strings.xml`; tầng data trả **loại lỗi**, UI tự chọn câu chữ.

## 3. Cấu trúc package

```
com.uit.vocabbuilder/
├── data/
│   ├── remote/{api,dto,mapper}        Retrofit, DTO JSON, mapper DTO -> domain    (TV3: API)
│   ├── local/{entity,dao,database,mapper}  Room, mapper Entity <-> domain         (TV2: database)
│   └── repository/                    Implementation của interface trong domain
├── domain/
│   ├── model/                         Model dùng chung (không phụ thuộc Room/Retrofit)
│   ├── repository/                    Interface Repository (hợp đồng, xem mục 4)
│   └── Speaker.kt                     Interface phát âm
├── ui/                                                                            (TV1: UI)
│   ├── navigation/  theme/  common/
│   └── search/  saved/  flashcard/  quiz/
├── tts/                               TtsManager (cài đặt Speaker)
├── VocabApp.kt                        Khởi tạo thủ công (DI), xem ngoại lệ ở mục 2
└── MainActivity.kt
```

`domain` là package mới: nó là chỗ hai bên (UI và data) cùng dựa vào, nên không bên nào bị
kéo theo khi bên kia đổi (đổi tên cột Room hoặc đổi JSON API không làm vỡ UI).

**Mapper:** mỗi module tự sở hữu mapper của mình, vì mapper chỉ hiểu một phía.
`data/remote/mapper` (DTO sang domain) thuộc TV3, `data/local/mapper` (Entity sang domain và ngược lại) thuộc TV2.
`data/mapper/DictionaryMapper` hiện có sẽ được tách theo cách này khi cài đặt hợp đồng.

## 4. Hợp đồng dữ liệu giữa 3 module

### 4.1 Model dùng chung (`domain/model`)

`Word` là từ **đã lưu**; `WordDetail` là kết quả tra từ (chưa lưu, có thể nhiều nghĩa).
Cả hai dùng chung khóa là `text` đã chuẩn hóa (xem 4.2). Không có `id` trong hợp đồng:
`id` là chi tiết của Room, UI chỉ cần `text`.

```kotlin
data class Word(                             // từ đã lưu: đúng MỘT nghĩa
    val text: String, val phonetic: String?, val partOfSpeech: String?,
    val definition: String, val example: String?,
    val isFavorite: Boolean,
)

data class WordDetail(                       // kết quả tra từ: nhiều nghĩa
    val text: String, val phonetic: String?, val meanings: List<Meaning>,
)
data class Meaning(val partOfSpeech: String?, val definitions: List<Definition>)
data class Definition(val text: String, val example: String?)

sealed interface LookupError {               // UI tự map sang string resource
    data object NotFound : LookupError
    data object Network : LookupError
    data class Server(val code: Int) : LookupError
    data object Unknown : LookupError        // JSON sai, exception không lường trước
}

sealed interface LookupResult {              // sealed tự định nghĩa, `when` kiểm tra đủ trường hợp
    data class Found(val detail: WordDetail) : LookupResult
    data class Failed(val error: LookupError) : LookupResult
}

sealed interface SaveResult {
    data object Saved : SaveResult
    data object AlreadyExists : SaveResult
    data object Failed : SaveResult
}

data class SearchRecord(val text: String, val searchedAt: Long)   // lịch sử tra: mỗi từ một dòng

data class QuizAnswerInput(                  // UI gửi lên khi làm xong; chưa có id/giờ
    val text: String, val chosenAnswer: String, val correctAnswer: String, val isCorrect: Boolean,
)
data class QuizAnswer(                       // câu trả lời đã lưu; giữ text + đáp án đúng để xem lại
    val text: String, val chosenAnswer: String, val correctAnswer: String, val isCorrect: Boolean,
)
data class QuizSession(
    val id: Long, val startedAt: Long, val finishedAt: Long,
    val totalQuestions: Int, val correctCount: Int,
)
data class QuizSessionDetail(val session: QuizSession, val answers: List<QuizAnswer>)

sealed interface SaveQuizResult {
    data class Saved(val sessionId: Long) : SaveQuizResult
    data object Failed : SaveQuizResult
}
```

Ghi chú:

- **Yêu thích** nằm trong `Word` ngay từ S1 (thiết kế cả 4 phần theo #4); UI và logic bật/tắt làm ở S3 (#12).
- **Phiên quiz** chỉ được lưu khi làm xong (không có phiên "đang làm" trong DB), nên `QuizSession` luôn có `finishedAt`.
  `QuizSession.id` là khóa kỹ thuật duy nhất đi qua `domain`, vì một phiên không có khóa tự nhiên.
- **Audio:** phát âm dùng `TextToSpeech`, nên hợp đồng không có `audioUrl`. Cột `audioUrl` ở Room có thể giữ để dành, nhưng không đi qua `domain`.

### 4.2 Interface Repository (`domain/repository`)

Tách theo trách nhiệm để mỗi ViewModel chỉ phụ thuộc cái nó cần:

```kotlin
interface DictionaryRepository {                         // TV3
    suspend fun lookup(word: String): LookupResult
}

interface SavedWordRepository {                          // TV2
    val savedWords: Flow<List<Word>>
    fun isSaved(text: String): Flow<Boolean>
    suspend fun save(detail: WordDetail): SaveResult
    suspend fun delete(text: String): Boolean            // true nếu đã xóa

    val favoriteWords: Flow<List<Word>>                  // S3 (#12)
    suspend fun setFavorite(text: String, favorite: Boolean): Boolean   // false nếu từ chưa được lưu
}

interface SearchHistoryRepository {                      // TV2
    fun recent(limit: Int = 50): Flow<List<SearchRecord>>
    suspend fun record(text: String)                     // tra lại thì đưa lên đầu
    suspend fun delete(text: String)
    suspend fun clear()
}

interface QuizRepository {                               // TV2 (TV3 dùng)
    suspend fun saveSession(startedAt: Long, answers: List<QuizAnswerInput>): SaveQuizResult
    val sessions: Flow<List<QuizSession>>
    fun sessionDetail(sessionId: Long): Flow<QuizSessionDetail?>
    suspend fun clearHistory()
}
```

**Ghi lịch sử tra:** `DictionaryRepository.lookup` **chỉ tra từ**, không có tác dụng phụ. Khi `lookup` trả `Found`,
ViewModel gọi `SearchHistoryRepository.record(...)` riêng; lỗi ghi lịch sử không được làm hỏng kết quả tra.

**Lưu phiên quiz một lần:** `saveSession` ghi phiên và câu trả lời trong **một transaction** khi người dùng làm xong
(UI giữ câu trả lời trong bộ nhớ), nên không có phiên dở dang bị bỏ lại trong DB và không có chuyện "chốt" hai lần.
Số câu đúng và tổng số câu do repository tính từ `answers`.

**Thống kê** (#15, #18) tính từ `sessions` và `savedWords` nên chưa cần interface riêng; nếu truy vấn
tổng hợp cần tối ưu thì thêm sau theo quy trình 4.4.

**Khóa duy nhất của từ đã lưu là `text`**, chuẩn hóa bằng `trim().lowercase()` **một chỗ duy nhất**:
bên trong implementation của repository (không phải UI hay ViewModel). Nhờ vậy "Apple" và "apple"
là cùng một từ, và màn tra từ (chỉ có `WordDetail`, không có `id`) vẫn gọi được `delete(text)` để bỏ lưu.

**Quy tắc `save(detail)`:** lưu **định nghĩa đầu tiên của nghĩa (meaning) đầu tiên có định nghĩa**
(đúng với hành vi hiện tại của `DictionaryMapper`). Nếu `detail` không có nghĩa nào để lưu thì
trả `SaveResult.Failed`. Cho người dùng tự chọn nghĩa là mở rộng sau, sẽ đổi chữ ký qua quy trình 4.4.

**Báo lỗi:** implementation phải bắt lỗi DB/mạng và đổi sang kiểu kết quả ở trên, không để exception
lọt ra ViewModel. `SaveResult` phân biệt rõ "đã tồn tại" với "lỗi". Với `Flow` của Room, lỗi được bắt
bằng `catch` trong repository (ghi log, không làm crash luồng).

### 4.3 Ai sở hữu gì

| Module | Sở hữu | Không được làm |
|--------|--------|----------------|
| TV1 UI | `ui/*`, `tts/` | Import `data.*` (trừ ngoại lệ `VocabApp`) |
| TV2 Database | `data/local/*`, impl của `SavedWordRepository`, `SearchHistoryRepository`, `QuizRepository`, `data/local/mapper` | Trả Entity ra ngoài `data` |
| TV3 API | `data/remote/*`, `DictionaryRepository` impl, `data/remote/mapper` | Trả DTO ra ngoài `data` |
| Chung | `domain/*` | Sửa mà không qua quy trình 4.4, **kể cả TV1** khi cần thêm field cho model |

### 4.4 Quy trình đổi hợp đồng

Sửa file trong `domain/` là đổi hợp đồng giữa các module, nên:

1. Mở PR riêng chỉ chứa thay đổi hợp đồng (không lẫn logic khác).
2. Cần review của **cả 2 module còn lại**.
3. Merge PR hợp đồng **trước** các PR phụ thuộc vào nó. Trong lúc PR hợp đồng còn là draft, các module
   được code song song với **fake implementation** của interface (đặt trong test hoặc `debug`), để không bị chặn;
   khi hợp đồng đổi thì sửa theo.

## 5. Quyết định cần nhóm chốt

- [ ] Phạm vi ở mục 1: thiết kế hợp đồng cho cả 4 phần ở S1 (theo #4), triển khai theo S3/S4; và phần ngoài phạm vi
- [ ] Phiên quiz chỉ lưu khi làm xong qua `saveSession` (mục 4.2), thay vì `startQuiz`/`finishQuiz` hai bước
- [ ] `lookup` không ghi lịch sử; ViewModel gọi `record` riêng (mục 4.2)
- [ ] Thêm package `domain` (mục 3), hay giữ interface trong `data/repository`
- [ ] Kiểu kết quả lỗi: sealed tự định nghĩa (`LookupResult`, `SaveResult`, đề xuất) hay `kotlin.Result` kèm exception
- [ ] Khóa duy nhất của từ đã lưu là `text` chuẩn hóa `trim().lowercase()` (mục 4.2)
- [ ] `save(detail)` lưu nghĩa nào: định nghĩa đầu của nghĩa đầu (đề xuất), hay cho người dùng chọn
- [ ] Bọc TTS sau interface `Speaker` (mục 2, quy tắc 6)
- [ ] Hilt hay tiếp tục DI thủ công trong `VocabApp` (đề xuất: thủ công tới hết Sprint 1)
- [ ] Mỗi người clone, tạo nhánh và commit thử thành công (đầu việc cuối của issue #2)
