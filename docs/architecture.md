# Phạm vi, kiến trúc và hợp đồng dữ liệu

> **Trạng thái: ĐỀ XUẤT**, chờ cả nhóm duyệt (issue #2). Mục nào còn dấu `[ ]` ở phần
> "Quyết định cần nhóm chốt" là chưa thống nhất.

## 1. Phạm vi tính năng

Hai việc khác nhau, theo issue #4 (S1), #12 (S3), #15 (S4):

- **Thiết kế** (schema, Entity, DAO, interface Repository): làm **một lần ở Sprint 1 cho cả 4 phần**
  (từ đã lưu, yêu thích, lịch sử tra, phiên quiz), để các module bám vào cùng một hợp đồng.
- **Triển khai tính năng** (UI, logic, truy vấn): làm dần theo sprint.

| Tính năng | Thiết kế hợp đồng/schema | Hiện trạng và issue triển khai |
|-----------|:------------------------:|--------------------------------|
| Tra từ qua Free Dictionary API | S1 | Đã có bản cơ bản; hoàn thiện ở S2 (#6, #7) |
| Phát âm bằng `TextToSpeech` | S1 (`Speaker`) | Đã có bản cơ bản; hoàn thiện ở S2 (#7) |
| Lưu / sửa / xóa từ, tìm kiếm, lọc (Room) | S1, bổ sung S3 | Đã làm ở S3 (#11) |
| Đánh dấu yêu thích, trạng thái đã biết / chưa nhớ | S1, bổ sung S3 | Đã làm ở S3 (#11, #12) |
| Lịch sử tra từ | S1 | Đã làm ở S3 (#12) |
| Thẻ lật (flashcard) | S1 (dùng `SavedWordRepository`) | Đã có bản cơ bản; hoàn thiện ở S4 (#16) |
| Trắc nghiệm từ danh sách đã lưu | S1 (dùng `SavedWordRepository`) | Đã có bản cơ bản; hoàn thiện ở S4 (#17) |
| Lưu phiên quiz, kết quả, thống kê | S1, bổ sung S4 | Tầng dữ liệu đã làm ở S4 (#15); màn Result/Statistics ở #18 |
| Dịch nghĩa sang tiếng Việt | S6 | Đã làm ở S6 (#49): MyMemory qua `TranslationRepository`, bản dịch tự động, không lưu vào DB |

**Ngoài phạm vi (không làm trong đồ án):** đăng nhập/tài khoản, đồng bộ đám mây,
chế độ offline cho việc tra từ mới.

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
    val isFavorite: Boolean = false,
    val isKnown: Boolean = false,            // S3 (#11): "đã biết"; false là "chưa nhớ"
)

enum class WordFilter { ALL, LEARNING, KNOWN, FAVORITE }      // S3 (#11): LEARNING = chưa nhớ
data class WordCounts(val total: Int, val known: Int, val favorite: Int) {   // learning = total - known
    fun of(filter: WordFilter): Int
}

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

data class QuizAnswerInput(                  // UI gửi lên khi làm xong; KHÔNG có isCorrect
    val text: String, val chosenAnswer: String, val correctAnswer: String,
)
data class QuizAnswer(                       // câu trả lời đã lưu; giữ text + đáp án đúng để xem lại
    val position: Int,                       // 0-based, đúng thứ tự UI gửi lên
    val text: String, val chosenAnswer: String, val correctAnswer: String,
    val isCorrect: Boolean,                  // do repository tính: chosenAnswer == correctAnswer
)
data class QuizSession(
    val id: Long, val startedAt: Long, val finishedAt: Long,
    val totalQuestions: Int, val correctCount: Int,
) { val accuracy: Float }                    // S4 (#15): correctCount / totalQuestions, 0 nếu không có câu
data class QuizSessionDetail(val session: QuizSession, val answers: List<QuizAnswer>)   // answers sắp theo position

sealed interface SaveQuizResult {
    data class Saved(val sessionId: Long) : SaveQuizResult
    data object Failed : SaveQuizResult
}

data class QuizStats(                        // S4 (#15): tổng hợp mọi phiên; chưa có phiên thì mọi số là 0
    val sessionCount: Int = 0, val totalQuestions: Int = 0, val correctCount: Int = 0,
    val wordsPracticed: Int = 0,             // số từ khác nhau đã gặp trong quiz
    val lastFinishedAt: Long? = null,
) { val wrongCount: Int; val accuracy: Float }
data class WordQuizStats(val text: String, val attempts: Int, val correctCount: Int) {   // S4 (#15)
    val wrongCount: Int; val accuracy: Float
}
```

Ghi chú:

- **Yêu thích** nằm trong `Word` ngay từ S1 (thiết kế cả 4 phần theo #4); UI và logic bật/tắt làm ở S3 (#12).
  `isFavorite` có giá trị mặc định `false` để chỗ đang tạo `Word` (flashcard, quiz, preview) không phải sửa.
  Phía Room: cột `isFavorite INTEGER NOT NULL DEFAULT 0` và tăng `version`; app chưa phát hành nên dùng
  fallback chỉ ở bản debug, **trước khi phát hành phải có Migration** (khớp schema ở #23).
  **Lưu ý cho UI:** bỏ lưu một từ là xóa luôn đánh dấu yêu thích của từ đó.
- **Phiên quiz** chỉ được lưu khi làm xong (không có phiên "đang làm" trong DB), nên `QuizSession` luôn có `finishedAt`.
  `QuizSession.id` là khóa kỹ thuật duy nhất đi qua `domain`, vì một phiên không có khóa tự nhiên.
- **Audio:** phát âm dùng `TextToSpeech`, nên hợp đồng không có `audioUrl`. Cột `audioUrl` ở Room có thể giữ để dành, nhưng không đi qua `domain`.

### 4.2 Interface Repository (`domain/repository`)

Tách theo trách nhiệm để mỗi ViewModel chỉ phụ thuộc cái nó cần.
**Quy ước kiểu thành viên:** luồng dữ liệu **không tham số** là `val` (`savedWords`, `favoriteWords`, `sessions`);
cần tham số thì là `fun` (`isSaved(text)`, `recent(limit)`, `sessionDetail(id)`).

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
    fun isFavorite(text: String): Flow<Boolean>          // S3 (#12): nút yêu thích ở màn Chi tiết

    // S3 (#11): tìm kiếm, lọc, sửa
    fun search(query: String = "", filter: WordFilter = WordFilter.ALL, deckId: Long? = null): Flow<List<Word>>   // S6 (#53): deckId lọc theo bộ
    val counts: Flow<WordCounts>
    fun countsInDeck(deckId: Long): Flow<WordCounts>     // S6 (#53)
    suspend fun update(text: String, definition: String, example: String?): Boolean  // false nếu chưa lưu / nghĩa trống
    suspend fun setKnown(text: String, known: Boolean): Boolean         // false nếu từ chưa được lưu

    // S3 (#12): truy vấn cho Flashcard/Quiz (suspend, ảnh chụp một lần cho mỗi lượt học)
    suspend fun studyWords(filter: WordFilter = WordFilter.ALL, limit: Int = 20, deckId: Long? = null): List<Word>   // ngẫu nhiên
    suspend fun distractors(text: String, count: Int = 3): List<String>   // đáp án sai: nghĩa của từ khác, không trùng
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

    // S4 (#15): thống kê
    val stats: Flow<QuizStats>
    fun weakWords(limit: Int = 10): Flow<List<WordQuizStats>>   // từ sai ít nhất một lần, sai nhiều nhất trước
}

interface DeckRepository {                               // TV2, S6 (#53)
    val decks: Flow<List<Deck>>                          // kèm số từ, theo tên
    val memberships: Flow<Map<String, Set<Long>>>        // từ -> id các bộ chứa nó
    suspend fun create(name: String): DeckResult         // Saved / InvalidName / NameTaken / Failed
    suspend fun rename(id: Long, name: String): DeckResult
    suspend fun delete(id: Long): Boolean                // từ trong bộ vẫn còn
    suspend fun setDecks(text: String, deckIds: Set<Long>): Boolean
}

interface BackupRepository {                             // TV2, S6 (#52), ở domain/backup
    suspend fun export(format: BackupFormat, open: () -> OutputStream?): ExportResult
    suspend fun import(policy: DuplicatePolicy, open: () -> InputStream?): ImportResult
}

interface ProgressRepository {                           // TV2, S6 (#54)
    val progress: Flow<StudyProgress>
}
```

**Ghi lịch sử tra:** `DictionaryRepository.lookup` **chỉ tra từ**, không có tác dụng phụ. Khi `lookup` trả `Found`,
ViewModel gọi `SearchHistoryRepository.record(detail.text)` riêng; lỗi ghi lịch sử không được làm hỏng kết quả tra.
`record` nhận **`WordDetail.text`** (từ chuẩn do từ điển trả về, không phải chữ người dùng gõ) và dùng cùng quy tắc
chuẩn hóa `trim().lowercase()` như từ đã lưu, nên "Apple" và "apple" là một dòng và "tra lại thì đưa lên đầu" đúng.

**Lưu phiên quiz một lần:** `saveSession` ghi phiên và câu trả lời trong **một transaction** khi người dùng làm xong
(UI giữ câu trả lời trong bộ nhớ), nên không có phiên dở dang bị bỏ lại trong DB và không có chuyện "chốt" hai lần.
Repository tự tính `isCorrect` (so `chosenAnswer` với `correctAnswer`), `totalQuestions` và `correctCount` từ `answers`,
nên số liệu không thể lệch với câu trả lời. Repository lưu `position` theo thứ tự gửi lên và trả `answers` sắp theo `position`.
`answers` rỗng thì trả `SaveQuizResult.Failed` (không tạo phiên rỗng).

**Tìm kiếm và lọc (S3, #11):** `search` tìm `query` (đã chuẩn hóa như khóa) **ở bất kỳ vị trí nào trong từ**,
từ bắt đầu bằng `query` đứng trước, rồi mới nhất trước. Ký tự `%` và `_` được tìm đúng nghĩa đen. `query` rỗng là
tất cả. `update` chỉ sửa nghĩa và ví dụ: khóa `text` không đổi nên không thể tạo từ trùng; muốn "đổi chữ" thì xóa
rồi tra lưu lại. Màn Đã lưu phân biệt hai trạng thái rỗng: sổ trống (`counts.total == 0`, gợi ý đi tra từ) và
không có từ khớp (gợi ý xóa bộ lọc).

**Truy vấn cho module học (S3, #12):** Flashcard/Quiz gọi `studyWords(filter, limit)` một lần khi bắt đầu lượt,
không collect `Flow`, để thứ tự không bị xáo lại khi người dùng đánh dấu "đã biết" giữa chừng. Câu trắc nghiệm
lấy đáp án sai bằng `distractors(text)`: có thể trả ít hơn `count` khi sổ từ ít, UI tự quyết số từ tối thiểu.

**Thời gian:** repository không gọi `System.currentTimeMillis()` trực tiếp. Mọi thời điểm do repository tạo
(`finishedAt`, `searchedAt`) lấy từ một `Clock` được tiêm vào constructor, để unit test điều khiển được giờ;
`startedAt` do UI truyền vào vì chỉ UI biết lúc bắt đầu làm bài.

**Thống kê (S4, #15):** `QuizRepository.stats` tính tổng số phiên, số câu, số câu đúng, tỉ lệ đúng và số từ đã
luyện bằng một câu SQL tổng hợp (không tải hết phiên lên bộ nhớ); `sessions` là lịch sử quiz. `weakWords(limit)` liệt kê
từ hay sai: sai nhiều lần nhất trước, rồi tỉ lệ đúng thấp trước, rồi theo chữ cái; từ chưa sai lần nào không có mặt.
Cả hai là `Flow` nên màn Statistics (#18) tự cập nhật sau `saveSession`/`clearHistory`. Số từ trong sổ (tổng / đã biết /
yêu thích) vẫn lấy từ `SavedWordRepository.counts`.

**Khóa duy nhất của từ là `text`** (từ đã lưu **và** lịch sử tra), chuẩn hóa bằng `trim().lowercase()` **một chỗ duy nhất**:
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
- [ ] Lịch sử tra dùng cùng khóa `text` chuẩn hóa và lưu `WordDetail.text`; `isCorrect` do repository tính; thứ tự câu trả lời theo `position` (mục 4.1, 4.2)
- [ ] Repository nhận `Clock` qua constructor thay vì gọi `System.currentTimeMillis()` (mục 4.2)
- [ ] Thêm package `domain` (mục 3), hay giữ interface trong `data/repository`
- [ ] Kiểu kết quả lỗi: sealed tự định nghĩa (`LookupResult`, `SaveResult`, đề xuất) hay `kotlin.Result` kèm exception
- [ ] Khóa duy nhất của từ đã lưu là `text` chuẩn hóa `trim().lowercase()` (mục 4.2)
- [ ] `save(detail)` lưu nghĩa nào: định nghĩa đầu của nghĩa đầu (đề xuất), hay cho người dùng chọn
- [ ] Bọc TTS sau interface `Speaker` (mục 2, quy tắc 6)
- [ ] Hilt hay tiếp tục DI thủ công trong `VocabApp` (đề xuất: thủ công tới hết Sprint 1)
- [ ] Mỗi người clone, tạo nhánh và commit thử thành công (đầu việc cuối của issue #2)
