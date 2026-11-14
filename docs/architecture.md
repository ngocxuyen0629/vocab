# Phạm vi, kiến trúc và hợp đồng dữ liệu

> **Trạng thái: ĐỀ XUẤT**, chờ cả nhóm duyệt (issue #2). Mục nào còn dấu `[ ]` ở phần
> "Quyết định cần nhóm chốt" là chưa thống nhất.

## 1. Phạm vi tính năng

| Nhóm | Tính năng | Sprint 1 | Ghi chú |
|------|-----------|:--------:|---------|
| Tra từ | Tra từ qua Free Dictionary API (phiên âm, nghĩa, ví dụ) | ✅ | Đã có |
| Tra từ | Phát âm bằng `TextToSpeech` | ✅ | Đã có |
| Từ đã lưu | Lưu / xóa từ, xem danh sách (Room) | ✅ | Đã có |
| Từ đã lưu | Đánh dấu yêu thích | ⏭ | Cần đổi schema |
| Tra từ | Lịch sử tra từ | ⏭ | Cần đổi schema |
| Ôn tập | Thẻ lật (flashcard) | ✅ | Đã có |
| Ôn tập | Trắc nghiệm từ danh sách đã lưu | ✅ | Đã có |
| Ôn tập | Lưu lịch sử làm quiz, thống kê | ⏭ | Cần đổi schema |

**Ngoài phạm vi (không làm trong đồ án):** đăng nhập/tài khoản, đồng bộ đám mây,
dịch nghĩa sang tiếng Việt qua API, chế độ offline cho việc tra từ mới.

## 2. Kiến trúc MVVM

```mermaid
flowchart LR
    UI["UI (Compose)<br/>Screen / Content"] -->|sự kiện| VM["ViewModel<br/>StateFlow&lt;UiState&gt;"]
    VM -->|UiState| UI
    VM --> REPO["Repository<br/>(interface)"]
    REPO --> API["Retrofit<br/>DictionaryApi"]
    REPO --> DAO["Room<br/>DAO / Entity"]
```

**Quy tắc phụ thuộc (một chiều, từ trên xuống):**

1. `ui` chỉ biết `ViewModel`; không gọi Repository, DAO hay Retrofit trực tiếp.
2. `ViewModel` chỉ biết **interface** Repository, không biết Room hay Retrofit.
3. `Repository` là nơi duy nhất biết cả API lẫn Room, và là nơi map DTO/Entity sang model dùng chung.
4. Luồng dữ liệu một chiều: UI gửi sự kiện, ViewModel cập nhật `StateFlow`, UI vẽ lại.

**Quy ước UI:**

- Mỗi màn hình tách `XxxScreen(vm)` (lấy state) và `XxxScreenContent(state, onEvent...)` (chỉ vẽ, preview được).
- `UiState` là immutable `data class`; trạng thái loại trừ nhau (đang tải / có dữ liệu / lỗi) dùng `sealed interface`, không dùng 3 cờ rời.
- Mọi coroutine chạy trong `viewModelScope`; thao tác DB/mạng phải bắt lỗi, không để crash.
- Chuỗi hiển thị nằm trong `strings.xml`; tầng data trả **loại lỗi**, UI tự chọn câu chữ.

## 3. Cấu trúc package

```
com.uit.vocabbuilder/
├── data/
│   ├── remote/{api,dto}      Retrofit + DTO JSON       (TV3: API)
│   ├── local/{entity,dao,database}  Room                (TV2: database)
│   ├── mapper/               DTO/Entity -> model chung
│   └── repository/           Implementation của interface
├── domain/
│   ├── model/                Model dùng chung (không phụ thuộc Room/Retrofit)
│   └── repository/           Interface Repository (hợp đồng, xem mục 4)
├── ui/                       (TV1: UI)
│   ├── navigation/  theme/  common/
│   └── search/  saved/  flashcard/  quiz/
├── tts/                      TextToSpeech
├── VocabApp.kt               Khởi tạo thủ công (DI)
└── MainActivity.kt
```

`domain` là package mới: nó là chỗ hai bên (UI và data) cùng dựa vào, nên không bên nào bị
kéo theo khi bên kia đổi (đổi tên cột Room hoặc đổi JSON API không làm vỡ UI).

## 4. Hợp đồng dữ liệu giữa 3 module

### 4.1 Model dùng chung (`domain/model`)

```kotlin
data class Word(
    val id: Long, val text: String, val phonetic: String?, val partOfSpeech: String?,
    val definition: String, val example: String?, val audioUrl: String?,
    val isFavorite: Boolean,
)

data class WordDetail(                       // kết quả tra từ, chưa lưu
    val text: String, val phonetic: String?, val audioUrl: String?,
    val meanings: List<Meaning>,
)
data class Meaning(val partOfSpeech: String?, val definitions: List<Definition>)
data class Definition(val text: String, val example: String?)

sealed interface LookupError {               // UI tự map sang string resource
    data object NotFound : LookupError
    data object Network : LookupError
    data class Server(val code: Int) : LookupError
}
```

### 4.2 Interface Repository (`domain/repository`)

Tách theo trách nhiệm để mỗi ViewModel chỉ phụ thuộc cái nó cần:

```kotlin
interface DictionaryRepository {                         // TV3
    suspend fun lookup(word: String): Result<WordDetail, LookupError>
}

interface SavedWordRepository {                          // TV2
    val savedWords: Flow<List<Word>>
    fun isSaved(text: String): Flow<Boolean>
    suspend fun save(detail: WordDetail): Boolean        // false nếu đã tồn tại
    suspend fun delete(id: Long)
}
```

(`Result<T, E>` ở đây là kiểu kết quả có loại lỗi; có thể dùng `sealed` tự định nghĩa hoặc
`kotlin.Result` kèm exception riêng, xem phần quyết định.)

Các interface cho yêu thích, lịch sử tra, quiz sẽ thêm khi sprint tương ứng bắt đầu
(`SearchHistoryRepository`, `QuizRepository`), theo đúng quy tắc trên.

### 4.3 Ai sở hữu gì

| Module | Sở hữu | Không được làm |
|--------|--------|----------------|
| TV1 UI | `ui/*`, `domain/model` khi cần thêm field hiển thị | Import `data.*` |
| TV2 Database | `data/local/*`, `SavedWordRepository` impl | Trả Entity ra ngoài `data` |
| TV3 API | `data/remote/*`, `DictionaryRepository` impl | Trả DTO ra ngoài `data` |

### 4.4 Quy trình đổi hợp đồng

Sửa file trong `domain/` là đổi hợp đồng giữa các module, nên:

1. Mở PR riêng chỉ chứa thay đổi hợp đồng (không lẫn logic khác).
2. Cần review của **cả 2 module còn lại**.
3. Chỉ sau khi merge mới bắt đầu code phần phụ thuộc vào nó.

## 5. Quyết định cần nhóm chốt

- [ ] Phạm vi ở mục 1 (đặc biệt cột "Sprint 1" và phần ngoài phạm vi)
- [ ] Thêm package `domain` (mục 3), hay giữ interface trong `data/repository`
- [ ] Kiểu kết quả lỗi: `sealed` tự định nghĩa hay `kotlin.Result`
- [ ] Hilt hay tiếp tục DI thủ công trong `VocabApp` (đề xuất: thủ công tới hết Sprint 1)
- [ ] Mỗi người clone, tạo nhánh và commit thử thành công (đầu việc cuối của issue #2)
