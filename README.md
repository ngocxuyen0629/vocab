# Vocabulary Builder

Ứng dụng Android (Kotlin) tra từ điển và luyện từ vựng — Đồ án nhóm 2: API & dịch vụ web (SE114).

## Tính năng
- **Tra từ**: gọi [Free Dictionary API](https://dictionaryapi.dev/) lấy phiên âm, từ loại, nghĩa, ví dụ; báo lỗi rõ
  khi không có mạng, không tìm thấy từ hoặc máy chủ lỗi, có nút thử lại. Lưu **lịch sử tra** gần đây.
  Từ đã tra được lưu đệm để xem lại khi mất mạng; **gợi ý khi gõ** qua [Datamuse API](https://www.datamuse.com/api/).
- **Phát âm**: Android `TextToSpeech` API; chọn giọng Anh – Mỹ / Anh – Anh và tốc độ đọc.
- **Sổ từ**: lưu từ vào Room (SQLite) để học offline; tìm kiếm, lọc (tất cả / chưa nhớ / đã biết / yêu thích),
  sửa nghĩa và ví dụ, xóa, đánh dấu **yêu thích** và **đã biết**. Xếp từ vào **bộ** (IELTS, công việc...) rồi lọc sổ từ và học thẻ lật theo bộ.
- **Sao lưu**: xuất sổ từ ra JSON / CSV và nhập lại ở máy khác (Cài đặt → Sao lưu sổ từ).
- **Thẻ lật** (flashcard): lật thẻ, đánh dấu đã biết / chưa nhớ; ưu tiên từ đến hạn theo **lịch ôn ngắt quãng**
  (Leitner: 1, 2, 4, 8, 16, 32 ngày).
- **Trắc nghiệm** 4 chế độ: chọn nghĩa, điền từ vào câu ví dụ, nghe rồi gõ, nối từ với nghĩa; chấm điểm, xem lại câu sai; kết quả được lưu lại.
- **Thống kê**: số từ đã biết, tỉ lệ đúng, từ hay sai, lịch sử từng bài trắc nghiệm; **biểu đồ** từ mới theo tuần, tỉ lệ đúng theo ngày / tuần, số từ theo hộp ôn.
- **Từ của ngày**, **chuỗi ngày học** và **nhắc học** hằng ngày (WorkManager, Android 13+ xin quyền thông báo).
- **Cài đặt**: giọng đọc, giao diện sáng / tối / theo hệ thống, bật tắt và chọn giờ nhắc học.
- **Màn chào mừng** mỗi lần mở app (mở từ widget thì vào thẳng từ cần xem).

## Công nghệ
| Công nghệ | Mục đích |
|-----------|----------|
| Kotlin | Ngôn ngữ lập trình chính |
| Android Studio | IDE phát triển Android |
| Jetpack Compose + Material 3 | Xây dựng giao diện Android Native |
| Retrofit + OkHttp | Gọi REST API và xử lý HTTP |
| Room Database | Lưu trữ dữ liệu cục bộ (SQLite) |
| WorkManager | Nhắc học hằng ngày |
| Kotlin Coroutines + Flow | Xử lý bất đồng bộ và luồng dữ liệu |
| Git + GitHub | Quản lý source code và làm việc nhóm |

## Cấu trúc
```
app/src/main/java/com/uit/vocabbuilder/
├── domain/                  Hợp đồng giữa các module, không phụ thuộc Android
│   ├── model/               WordDetail, Word, LookupResult, Quiz…
│   ├── repository/          DictionaryRepository, SavedWordRepository, SearchHistoryRepository, QuizRepository
│   ├── settings/            Tùy chọn của người dùng
│   ├── study/               Từ của ngày, chuỗi ngày học
│   └── Speaker.kt           Interface phát âm
├── data/
│   ├── remote/              DictionaryApi (Retrofit), DTO, mapper DTO -> domain
│   ├── local/               Room: entity, dao, database (+ Migrations), mapper entity <-> domain
│   └── repository/          Cài đặt các interface trong domain/repository
├── tts/                     TtsManager (TextToSpeech, cài đặt Speaker)
├── reminder/                Nhắc học hằng ngày (WorkManager, thông báo)
├── ui/
│   ├── theme/               Màu, font Nunito, theme Material 3
│   ├── common/              Component dùng chung, icon, ViewModelFactory, StudyRules
│   ├── navigation/          AppNavigation, thanh tab dưới (5 tab), Screen
│   ├── welcome/             Màn chào mừng
│   ├── search/              Tra từ, lịch sử tra
│   ├── detail/              Chi tiết từ, lưu / yêu thích
│   ├── saved/               Sổ từ: tìm, lọc, sửa, xóa
│   ├── flashcard/           Thẻ lật
│   ├── quiz/                Trắc nghiệm (4 chế độ)
│   ├── settings/            Cài đặt
│   └── statistics/          Thống kê, xem lại bài làm
├── VocabApp.kt              Khởi tạo repository / TTS (DI thủ công)
└── MainActivity.kt          Màn chào mừng hoặc khung chính (MainContent)
```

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

## Kiểm thử
Toàn bộ test chạy trên JVM bằng Robolectric (`./gradlew testDebugUnitTest`), không cần emulator, và chạy trên CI ở
mỗi Pull Request.

| Nhóm | Ví dụ |
|------|-------|
| End-to-end UI | `ui/MainFlowTest` (`src/testDebug`): dựng khung chính của app với Room trong bộ nhớ và từ điển giả, đi hết luồng tra từ → lưu → sổ từ → thẻ lật → trắc nghiệm → thống kê; lỗi mạng rồi thử lại; từ không tồn tại; sổ từ trống |
| ViewModel | `SearchViewModelTest`, `WordDetailViewModelTest`, `QuizViewModelTest`… |
| Repository / DAO / migration | `SavedWordRepositoryImplTest`, `WordDaoTest`, `MigrationTest`… |
| API | `DictionaryMapperTest`, `DictionaryRepositoryImplTest` (JSON mẫu trong `test/resources`) |

Kịch bản demo và checklist kiểm tra trên máy thật: [docs/demo.md](docs/demo.md).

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

## Phân công
| Thành viên | Phần phụ trách |
|------------|----------------|
| TV1 – Xuyến | API từ điển, Repository tra từ, TTS, báo cáo kỹ thuật |
| TV2 – Vy | Room: schema, DAO, migration, sổ từ / lịch sử / kết quả quiz, dữ liệu demo |
| TV3 – Thịnh | Giao diện, điều hướng, thẻ lật, trắc nghiệm, thống kê, test UI end-to-end |
