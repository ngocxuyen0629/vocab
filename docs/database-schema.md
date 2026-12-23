# Room schema (`vocab.db`, version 6)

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
        INTEGER isKnown "0/1, mặc định 0 (v3)"
        INTEGER reviewBox "hộp ôn 0..6 (v5)"
        INTEGER dueAt "hạn ôn (v5)"
        INTEGER createdAt
    }
    decks {
        INTEGER id PK
        TEXT name UK "NOCASE"
        INTEGER createdAt
    }
    deck_words {
        INTEGER deckId PK,FK
        INTEGER wordId PK,FK "có index"
    }
    word_cache {
        TEXT word PK
        TEXT json
        INTEGER cachedAt "có index"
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
    decks ||--o{ deck_words : "gồm (CASCADE)"
    saved_words ||--o{ deck_words : "thuộc (CASCADE)"
```

## Các bảng

| Bảng | Entity | DAO | Repository (domain) |
|------|--------|-----|---------------------|
| `saved_words` | `SavedWord` | `WordDao` | `SavedWordRepository` (cả yêu thích) |
| `decks`, `deck_words` | `DeckEntity`, `DeckWordEntity` | `DeckDao` | `DeckRepository` (lọc từ theo bộ: `SavedWordRepository`) |
| `word_cache` | `WordCacheEntity` | `WordCacheDao` | `DictionaryRepository` (`CachedDictionaryRepository`) |
| `search_history` | `SearchHistoryEntity` | `SearchHistoryDao` | `SearchHistoryRepository` |
| `quiz_sessions`, `quiz_answers` | `QuizSessionEntity`, `QuizAnswerEntity` | `QuizDao` | `QuizRepository` |

`BackupDao` (`BackupRepository`) và `ProgressDao` (`ProgressRepository`) không có bảng riêng, chỉ đọc / ghi các bảng trên.

### Cột

`N` = cho phép NULL. Thời gian là epoch mili giây; cờ là 0/1.

| Bảng | Cột | Kiểu | N | Ý nghĩa |
|------|-----|------|---|---------|
| `saved_words` | `id` | INTEGER | | Khóa chính tự tăng |
| | `word` | TEXT | | Từ đã chuẩn hóa, duy nhất |
| | `phonetic` | TEXT | N | Phiên âm, vd. `/rɪˈzɪliənt/` |
| | `partOfSpeech` | TEXT | N | Loại từ theo API, vd. `adjective` |
| | `definition` | TEXT | | Nghĩa đã lưu, người dùng sửa được |
| | `example` | TEXT | N | Câu ví dụ, người dùng sửa được |
| | `audioUrl` | TEXT | N | Để dành, chưa dùng |
| | `isFavorite` | INTEGER | | Yêu thích, mặc định 0 |
| | `isKnown` | INTEGER | | 1 đã biết, 0 chưa nhớ (mặc định) |
| | `createdAt` | INTEGER | | Lúc lưu, dùng để sắp xếp |
| | `reviewBox` | INTEGER | | Hộp ôn Leitner 0..6, mặc định 0 |
| | `dueAt` | INTEGER | | Đến hạn ôn; 0 là ôn được ngay |
| `decks` | `id` | INTEGER | | Khóa chính tự tăng |
| | `name` | TEXT | | Tên bộ, duy nhất, không phân biệt hoa thường |
| | `createdAt` | INTEGER | | Lúc tạo |
| `deck_words` | `deckId`, `wordId` | INTEGER | | Khóa chính ghép, khóa ngoại tới `decks` và `saved_words` (CASCADE) |
| `search_history` | `word` | TEXT | | Khóa chính, từ đã chuẩn hóa |
| | `searchedAt` | INTEGER | | Lần tra gần nhất |
| `quiz_sessions` | `id` | INTEGER | | Khóa chính tự tăng |
| | `startedAt`, `finishedAt` | INTEGER | | Lúc bắt đầu và lúc làm xong |
| | `totalQuestions`, `correctCount` | INTEGER | | Số câu và số câu đúng |
| `quiz_answers` | `id` | INTEGER | | Khóa chính tự tăng |
| | `sessionId` | INTEGER | | Phiên chứa câu này (khóa ngoại, CASCADE) |
| | `position` | INTEGER | | Thứ tự câu, từ 0 |
| | `word` | TEXT | | Từ được hỏi, đã chuẩn hóa |
| | `chosenAnswer`, `correctAnswer` | TEXT | | Nghĩa đã chọn và nghĩa đúng |
| | `isCorrect` | INTEGER | | 1 nếu hai nghĩa trên bằng nhau |

### Index

| Index | Cột | Để làm gì |
|-------|-----|-----------|
| `index_saved_words_word` (unique) | `word` | Chống lưu trùng, tìm theo từ |
| `index_decks_name` (unique) | `name` | Chống trùng tên bộ |
| `index_deck_words_wordId` | `wordId` | Tìm các bộ của một từ, xóa theo từ |
| `index_search_history_searchedAt` | `searchedAt` | Lấy lịch sử mới nhất, cắt bớt dòng cũ |
| `index_quiz_answers_sessionId_position` (unique) | `sessionId`, `position` | Lấy câu trả lời của một phiên, chặn trùng vị trí |

### Màn hình dùng dữ liệu nào

| Màn | Đọc | Ghi |
|-----|-----|-----|
| Tra từ | `SearchHistoryRepository.recent` | `delete`, `clear` |
| Chi tiết từ | `isSaved`, `isFavorite`, `findSaved` (khi mất mạng) | `save`, `delete`, `setFavorite`, `SearchHistoryRepository.record` |
| Sổ từ vựng | `search`, `counts`, `countsInDeck`, `DeckRepository.decks`, `memberships` | `update`, `delete`, `setFavorite`, `setKnown`, `DeckRepository.*` |
| Thẻ lật | `dueWords`, `studyWords`, `DeckRepository.decks` | `review` |
| Trắc nghiệm | `studyWords`, `distractors` | `QuizRepository.saveSession` |
| Thống kê | `counts`, `stats`, `weakWords`, `sessions`, `sessionDetail`, `ProgressRepository.progress` | `clearHistory` |
| Cài đặt (Sao lưu) | `BackupRepository.export` | `BackupRepository.import` |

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
- **Đã biết / chưa nhớ** (v3, #11) là cột `isKnown` của `saved_words`, cùng quy tắc với yêu thích
  (`setKnown` trả `false` nếu chưa lưu). Từ mới lưu và từ có trước v3 đều là "chưa nhớ".
- **Tìm kiếm và lọc** (#11) là một câu truy vấn (`WordDao.search`): `word LIKE '%q%' ESCAPE '\'` cộng điều kiện
  lọc `isFavorite` / `isKnown`, sắp từ bắt đầu bằng `q` lên trước rồi `createdAt DESC`. Repository chuẩn hóa `q`
  và escape `%`, `_`, `\`. `WordDao.observeCounts` đếm tổng / đã biết / yêu thích cho chip lọc.
- **Sửa từ** (#11): `WordDao.updateContent` chỉ đổi `definition` và `example`, không đổi `word`, nên không thể
  đụng unique index. Nghĩa trống bị từ chối trong repository.
- **Truy vấn cho Flashcard/Quiz** (#12): `WordDao.random` (`ORDER BY RANDOM() LIMIT n`, cùng bộ lọc) và
  `WordDao.randomDefinitionsExcept` (định nghĩa của từ khác, `GROUP BY definition` để không trùng, loại cả
  định nghĩa bằng với nghĩa đúng).
- **Lịch sử tra**: `word` là khóa chính nên tra lại chỉ cập nhật `searchedAt` (dùng `@Upsert`, không đổi id).
  Mỗi lần ghi giữ tối đa 200 dòng mới nhất (`SearchHistoryRepositoryImpl.MAX_ENTRIES`); màn Tra từ hiện 20 dòng
  (`SearchViewModel.HISTORY_LIMIT`). Lịch sử được ghi ở `WordDetailViewModel` khi tra **thành công**, bằng
  `WordDetail.text`; mở lại từ lịch sử hay từ danh sách đã lưu cũng là một lần tra nên được đưa lên đầu.
- **Phiên quiz** chỉ được ghi khi làm xong, phiên và câu trả lời trong một transaction (`QuizDao.insertSessionWithAnswers`).
  Repository tự tính `isCorrect`, `totalQuestions`, `correctCount` và `position` theo thứ tự gửi lên.
- **Thống kê quiz** (#15): `QuizDao.observeStats` là một câu tổng hợp trên `quiz_sessions` (COUNT, SUM, MAX, luôn
  trả đúng một dòng, kể cả khi bảng rỗng) cộng `COUNT(DISTINCT word)` trên `quiz_answers`. `QuizDao.observeWeakWords`
  gộp `quiz_answers` theo `word`, chỉ giữ từ có ít nhất một câu sai. Không đổi schema nên không cần migration.
- `quiz_answers` lưu sẵn `word` và `correctAnswer`, không có khóa ngoại tới `saved_words`, nên xóa từ
  không làm mất kết quả quiz cũ. Xóa phiên thì câu trả lời bị xóa theo (CASCADE).
- **Thời gian** (`createdAt`, `searchedAt`, `finishedAt`) lấy từ `Clock` được tiêm vào repository.
- **Lỗi DB** được bắt trong repository, ghi log và đổi thành kết quả (`SaveResult.Failed`, `false`, danh sách rỗng),
  không ném ra ViewModel.
- **Lỗi trong Flow** (`savedWords`, `favoriteWords`, `isSaved`, `recent`, `sessions`, `sessionDetail`, `stats`, `weakWords`)
  được bắt bằng `catch`: Flow phát một giá trị rỗng (`emptyList()`, `false`, `null` hoặc `QuizStats()`) rồi **kết thúc**. Màn hình không nhận
  cập nhật nữa cho tới khi collect lại (ví dụ rời màn rồi quay lại). App không crash, nhưng nếu cần tự phục hồi
  thì phải thêm `retryWhen` theo quy trình đổi hợp đồng.
- **Bộ từ** (v6, #53): một từ thuộc được nhiều bộ. Xóa bộ hay xóa từ chỉ mất dòng ở `deck_words`. `NOCASE` chỉ gộp chữ
  ASCII nên `DeckRepositoryImpl` so thêm bằng Kotlin để "Du Lịch" và "DU LỊCH" cũng là trùng. Truy vấn từ có tham số
  `deckId`; null là không lọc theo bộ.
- **Sao lưu** (#52): file JSON có `format`, `version`, `decks`, `words`; CSV có dòng tiêu đề, các bộ cách nhau bằng `;`
  (`\` để escape). Gồm từ, yêu thích, đã biết, hộp ôn, hạn ôn, ngày lưu và bộ; không gồm lịch sử tra và quiz.
  File được kiểm tra hết trước khi ghi, và việc ghi nằm trong một transaction: hoặc nhập cả file, hoặc không đổi gì.
  Từ trùng thì người dùng chọn **bỏ qua** hoặc **thay bằng bản trong file** (mục
  nào file không có, vd. CSV chỉ có từ và nghĩa, thì giữ giá trị trong sổ). Thời gian trong CSV viết dạng chữ ISO 8601 (UTC)
  vì Excel làm hỏng số 13 chữ số; lúc nhập nhận cả hai dạng. Không có lựa chọn "giữ bản mới hơn" vì
  `saved_words` không lưu thời điểm sửa. Đổi định dạng file thì tăng `BackupCodec.VERSION`.
- **Biểu đồ tiến độ** (#54): `ProgressDao` trả mốc thời gian thô, `ProgressBuckets` gộp theo ngày / tuần (từ thứ Hai) bằng
  `Days.epochDay`. Khoảng không có dữ liệu vẫn có mặt với số 0; ngày không làm quiz khác với ngày sai hết.
- **Migration v1 → v2** gộp các từ trùng khác hoa thường (giữ dòng lưu sớm nhất) rồi đổi `word` về
  `lower(trim(word))`. `lower()` của SQLite chỉ đổi chữ ASCII, đủ cho từ tiếng Anh.
- **Migration v2 → v3** chỉ thêm cột `isKnown INTEGER NOT NULL DEFAULT 0`; dữ liệu cũ giữ nguyên.
- **Migration v3 → v4** thêm `word_cache`; **v4 → v5** thêm `reviewBox`, `dueAt`; **v5 → v6** thêm `decks`, `deck_words`.

## Test

Chạy trên JVM bằng Robolectric với DB trong bộ nhớ (`inMemoryDb()` trong `data/TestDb.kt`), không cần emulator:

```
./gradlew testDebugUnitTest
```

| Test | Kiểm tra |
|------|----------|
| `WordDaoTest`, `SearchHistoryDaoTest`, `QuizDaoTest` | Câu SQL: thứ tự, lọc, giới hạn, unique, khóa ngoại, CASCADE, bảng rỗng |
| `SavedWordRepositoryImplTest`, `SearchHistoryRepositoryImplTest`, `QuizRepositoryImplTest` | Chuẩn hóa từ, chấm điểm, `Clock`, transaction, lỗi DB không ném ra ngoài |
| `DeckRepositoryImplTest`, `BackupRepositoryImplTest`, `ProgressRepositoryImplTest` | Bộ từ; xuất rồi nhập lại, file hỏng, hoàn tác khi lỗi; thống kê theo ngày / tuần kể cả khi rỗng |
| `MigrationTest` | Nâng từ v1..v5 lên bản hiện tại mà không mất dữ liệu |
| `DemoSeederTest` (`src/testDebug`) | Số liệu của [bộ dữ liệu demo](demo-data.md) |

## Đổi schema

1. Sửa Entity và tăng `version` trong `AppDatabase`.
2. Viết `Migration` mới trong `Migrations.kt` và thêm vào `Migrations.ALL`.
3. Build để Room sinh file `<version>.json` trong `app/schemas`, rồi commit file đó.
4. Thêm trường hợp vào `MigrationTest`.

Không dùng `fallbackToDestructiveMigration()`, nên dữ liệu người dùng không bao giờ bị xóa khi nâng version.
