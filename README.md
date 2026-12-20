# Vocabulary Builder

Ứng dụng Android (Kotlin) tra từ điển và luyện từ vựng — Đồ án nhóm 2: API & dịch vụ web (SE114).

## Tính năng
- **Tra từ**: gọi [Free Dictionary API](https://dictionaryapi.dev/) lấy phiên âm, nghĩa, ví dụ.
- **Phát âm**: Android `TextToSpeech` API.
- **Lưu từ**: lưu vào Room (SQLite) để ôn tập offline.
- **Thẻ lật** (flashcard) và **trắc nghiệm** từ danh sách đã lưu.

## Công nghệ
| Công nghệ | Mục đích |
|-----------|----------|
| Kotlin | Ngôn ngữ lập trình chính |
| Android Studio | IDE phát triển Android |
| Jetpack Compose + Material 3 | Xây dựng giao diện Android Native |
| Retrofit + OkHttp | Gọi REST API và xử lý HTTP |
| Room Database | Lưu trữ dữ liệu cục bộ (SQLite) |
| Kotlin Coroutines + Flow | Xử lý bất đồng bộ và luồng dữ liệu |
| Git + GitHub | Quản lý source code và làm việc nhóm |

## Cấu trúc
```
app/src/main/java/com/uit/vocabbuilder/
├── data/
│   ├── remote/
│   │   ├── api/         DictionaryApi            (Retrofit interface, gọi Free Dictionary API)
│   │   └── dto/         DictionaryDto            (model JSON trả về từ API)
│   ├── local/
│   │   ├── entity/      SavedWord                (bảng Room)
│   │   ├── dao/         WordDao                  (truy vấn Room)
│   │   └── database/    AppDatabase
│   ├── mapper/          DictionaryMapper         (DTO -> SavedWord)
│   └── repository/      WordRepository           (gộp API + Room)
├── tts/                 TtsManager               (TextToSpeech phát âm)
├── ui/
│   ├── navigation/      AppNavHost               (bottom navigation 4 tab)
│   ├── common/          ViewModelFactory         (code dùng chung của UI)
│   ├── search/          SearchScreen, SearchViewModel        (tra từ, lịch sử tra)
│   ├── saved/           SavedScreen, SavedWordsViewModel     (sổ từ: tìm kiếm, lọc, sửa, xóa)
│   ├── flashcard/       FlashcardScreen                      (thẻ lật)
│   └── quiz/            QuizScreen                           (trắc nghiệm)
├── VocabApp.kt          (khởi tạo repository/TTS thủ công)
└── MainActivity.kt
```

> `SavedViewModel` (bản cũ, dùng `WordRepository`) còn dùng cho Thẻ lật và Trắc nghiệm tới khi hai màn này
> chuyển sang `SavedWordRepository.studyWords` / `distractors` (S4).

Phạm vi, kiến trúc MVVM và hợp đồng dữ liệu giữa các module: xem [docs/architecture.md](docs/architecture.md).

## Chạy dự án
1. Mở thư mục này bằng Android Studio (Ladybug trở lên, JDK 17+).
2. Sync Gradle, chọn emulator/thiết bị (minSdk 24) rồi Run.

Dòng lệnh (dùng Gradle wrapper, không cần cài Gradle):
```
./gradlew assembleDebug        # build APK debug  (Windows: gradlew.bat assembleDebug)
./gradlew lintDebug            # lint
./gradlew testDebugUnitTest    # unit test
```
Nạp dữ liệu mẫu để demo (40 từ, lịch sử tra, 3 bài trắc nghiệm): xem [docs/demo-data.md](docs/demo-data.md).
Schema và test của database: xem [docs/database-schema.md](docs/database-schema.md).

`local.properties` (đường dẫn Android SDK) do Android Studio tự tạo, **không commit**.

## Quy ước Git

### Nhánh (branch)
- `main`: luôn chạy được, **không commit trực tiếp** — chỉ merge qua Pull Request.
- Mỗi việc một nhánh, tạo từ `main` mới nhất: `<type>/<mô-tả-ngắn-kebab-case>`
  - Ví dụ: `feat/search-screen`, `fix/room-crash`, `docs/update-readme`.

### Commit message (Conventional Commits)
```
<type>(<scope>): <mô tả ngắn>

[nội dung chi tiết - tùy chọn]
```

| Type | Dùng khi |
|------|----------|
| `feat` | Thêm tính năng mới |
| `fix` | Sửa lỗi |
| `refactor` | Sửa code nhưng không đổi hành vi |
| `style` | Format, đổi tên, UI nhỏ (không đổi logic) |
| `docs` | Sửa tài liệu / README |
| `test` | Thêm hoặc sửa test |
| `chore` | Gradle, dependency, cấu hình, việc vặt |

**Scope** (tùy chọn): `search`, `saved`, `flashcard`, `quiz`, `api`, `db`, `tts`, `ui`, `nav`, `build`.

**Quy tắc viết:**
- Dòng tiêu đề ≤ 72 ký tự, viết thường, **không** kết thúc bằng dấu chấm.
- Dùng thể mệnh lệnh: `add`, `fix`, `update` (không viết `added`, `fixed`).
- Một commit = một thay đổi logic; không gộp nhiều việc không liên quan.
- Không commit file build/cá nhân (`build/`, `local.properties`, `.idea/` cá nhân).

Ví dụ:
```
feat(search): add dictionary lookup screen
fix(db): prevent duplicate saved words
refactor(api): move DTO mapping to DictionaryMapper
docs: add git conventions to README
chore(build): bump Room to 2.6.1
```

### Pull Request
- Tiêu đề theo cùng quy ước commit; mô tả rõ làm gì, cách test.
- Cần ít nhất **1 thành viên review** trước khi merge.
- `git pull --rebase origin main` trước khi tạo PR để tránh conflict.
- Merge xong thì xóa nhánh.

## Phân công (gợi ý)
| Phần | Người phụ trách |
|------|-----------------|
| API + Repository | |
| Room + màn Đã lưu | |
| Thẻ lật + TTS | |
| Trắc nghiệm + UI/theme | |
