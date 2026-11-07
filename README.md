# Vocabulary Builder

Ứng dụng Android (Kotlin) tra từ điển và luyện từ vựng — Đồ án nhóm 2: API & dịch vụ web (SE114).

## Tính năng
- **Tra từ**: gọi [Free Dictionary API](https://dictionaryapi.dev/) lấy phiên âm, nghĩa, ví dụ.
- **Phát âm**: Android `TextToSpeech` API.
- **Lưu từ**: lưu vào Room (SQLite) để ôn tập offline.
- **Thẻ lật** (flashcard) và **trắc nghiệm** từ danh sách đã lưu.

## Công nghệ
Kotlin · Jetpack Compose (Material 3) · Navigation Compose · ViewModel + StateFlow · Retrofit/Gson · Room (KSP)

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
│   ├── search/          SearchScreen, SearchViewModel        (tra từ)
│   ├── saved/           SavedScreen, SavedViewModel          (từ đã lưu)
│   ├── flashcard/       FlashcardScreen                      (thẻ lật)
│   └── quiz/            QuizScreen                           (trắc nghiệm)
├── VocabApp.kt          (khởi tạo repository/TTS thủ công)
└── MainActivity.kt
```

> `SavedViewModel` được dùng chung cho 3 màn: Đã lưu, Thẻ lật, Trắc nghiệm.

## Chạy dự án
1. Mở thư mục này bằng Android Studio (Ladybug trở lên, JDK 17+).
2. Sync Gradle, chọn emulator/thiết bị (minSdk 24) rồi Run.

## Phân công (gợi ý)
| Phần | Người phụ trách |
|------|-----------------|
| API + Repository | |
| Room + màn Đã lưu | |
| Thẻ lật + TTS | |
| Trắc nghiệm + UI/theme | |
