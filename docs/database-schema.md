# Room schema (`vocab.db`, version 2)

Thiết kế theo hợp đồng ở [architecture.md](architecture.md) mục 4. Schema đầy đủ của từng
version do Room sinh ở `app/schemas/com.uit.vocabbuilder.data.local.database.AppDatabase/`.

```mermaid
erDiagram
    saved_words {
        INTEGER id PK
        TEXT word UK "trim + lowercase"
        TEXT phonetic
        TEXT partOfSpeech
        TEXT definition
        TEXT example
        TEXT audioUrl "để dành, không qua domain"
        INTEGER isFavorite "0/1, mặc định 0"
        INTEGER createdAt
    }
    search_history {
        TEXT word PK "trim + lowercase"
        INTEGER searchedAt "có index"
    }
    quiz_sessions {
        INTEGER id PK
        INTEGER startedAt
        INTEGER finishedAt
        INTEGER totalQuestions
        INTEGER correctCount
    }
    quiz_answers {
        INTEGER id PK
        INTEGER sessionId FK
        INTEGER position "unique cùng sessionId"
        TEXT word
        TEXT chosenAnswer
        TEXT correctAnswer
        INTEGER isCorrect
    }

    quiz_sessions ||--o{ quiz_answers : "gồm (CASCADE)"
```

## Các bảng

| Bảng | Entity | DAO | Repository (domain) |
|------|--------|-----|---------------------|
| `saved_words` | `SavedWord` | `WordDao` | `SavedWordRepository` (cả yêu thích) |
| `search_history` | `SearchHistoryEntity` | `SearchHistoryDao` | `SearchHistoryRepository` |
| `quiz_sessions`, `quiz_answers` | `QuizSessionEntity`, `QuizAnswerEntity` | `QuizDao` | `QuizRepository` |

## Quy tắc

- **Khóa của từ** là `word` đã chuẩn hóa `trim().lowercase()`, làm ở một chỗ (`normalizeWord` trong
  `data/local/mapper`) và chỉ gọi trong implementation của repository. "Apple" và "apple" là một từ,
  ở cả `saved_words` lẫn `search_history`.
- **Lưu từ từ màn Word Detail** (#8): gọi `SavedWordRepository.save(detail)`, lưu định nghĩa đầu tiên của nghĩa
  đầu tiên có định nghĩa. Chống trùng nhờ unique index trên `word` + `OnConflictStrategy.IGNORE`: lưu lại
  (kể cả khác hoa thường hay bấm nhiều lần) trả `SaveResult.AlreadyExists` và giữ nguyên dòng cũ. Nút Lưu/Bỏ lưu
  theo dõi `isSaved(text)`; Flow này tự phát giá trị mới sau `save`/`delete`.
- **Yêu thích** là cột `isFavorite` của `saved_words`: chỉ từ đã lưu mới đánh dấu được
  (`setFavorite` trả `false` nếu chưa lưu), và bỏ lưu là mất luôn đánh dấu.
- **Lịch sử tra**: `word` là khóa chính nên tra lại chỉ cập nhật `searchedAt` (dùng `@Upsert`, không đổi id).
  Mỗi lần ghi giữ tối đa 200 dòng mới nhất (`SearchHistoryRepositoryImpl.MAX_ENTRIES`).
- **Phiên quiz** chỉ được ghi khi làm xong, phiên và câu trả lời trong một transaction (`QuizDao.insertSessionWithAnswers`).
  Repository tự tính `isCorrect`, `totalQuestions`, `correctCount` và `position` theo thứ tự gửi lên.
- `quiz_answers` lưu sẵn `word` và `correctAnswer`, không có khóa ngoại tới `saved_words`, nên xóa từ
  không làm mất kết quả quiz cũ. Xóa phiên thì câu trả lời bị xóa theo (CASCADE).
- **Thời gian** (`createdAt`, `searchedAt`, `finishedAt`) lấy từ `Clock` được tiêm vào repository.
- **Lỗi DB** được bắt trong repository, ghi log và đổi thành kết quả (`SaveResult.Failed`, `false`, danh sách rỗng),
  không ném ra ViewModel.
- **Lỗi trong Flow** (`savedWords`, `favoriteWords`, `isSaved`, `recent`, `sessions`, `sessionDetail`) được bắt bằng
  `catch`: Flow phát một giá trị rỗng (`emptyList()`, `false` hoặc `null`) rồi **kết thúc**. Màn hình không nhận
  cập nhật nữa cho tới khi collect lại (ví dụ rời màn rồi quay lại). App không crash, nhưng nếu cần tự phục hồi
  thì phải thêm `retryWhen` theo quy trình đổi hợp đồng.
- **Migration v1 → v2** gộp các từ trùng khác hoa thường (giữ dòng lưu sớm nhất) rồi đổi `word` về
  `lower(trim(word))`. `lower()` của SQLite chỉ đổi chữ ASCII, đủ cho từ tiếng Anh.

## Đổi schema

1. Sửa Entity và tăng `version` trong `AppDatabase`.
2. Viết `Migration` mới trong `Migrations.kt` và thêm vào `Migrations.ALL`.
3. Build để Room sinh file `<version>.json` trong `app/schemas`, rồi commit file đó.
4. Thêm trường hợp vào `MigrationTest`.

Không dùng `fallbackToDestructiveMigration()`, nên dữ liệu người dùng không bao giờ bị xóa khi nâng version.
