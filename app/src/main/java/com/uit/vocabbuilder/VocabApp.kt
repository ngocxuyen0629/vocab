package com.uit.vocabbuilder

import android.app.Application
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.api.PhraseApi
import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.api.SuggestionApi
import com.uit.vocabbuilder.data.repository.BackupRepositoryImpl
import com.uit.vocabbuilder.data.repository.CachedDictionaryRepository
import com.uit.vocabbuilder.data.repository.DeckRepositoryImpl
import com.uit.vocabbuilder.data.repository.DictionaryRepositoryImpl
import com.uit.vocabbuilder.data.repository.PhraseRepositoryImpl
import com.uit.vocabbuilder.data.repository.PrefsSettingsRepository
import com.uit.vocabbuilder.data.repository.PrefsStudyStreak
import com.uit.vocabbuilder.data.repository.ProgressRepositoryImpl
import com.uit.vocabbuilder.data.repository.QuizRepositoryImpl
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import com.uit.vocabbuilder.data.repository.SearchHistoryRepositoryImpl
import com.uit.vocabbuilder.data.repository.TranslationRepositoryImpl
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.data.repository.WordSuggestionRepositoryImpl
import com.uit.vocabbuilder.domain.backup.BackupRepository
import com.uit.vocabbuilder.domain.repository.DeckRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.PhraseRepository
import com.uit.vocabbuilder.domain.repository.ProgressRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.domain.repository.TranslationRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.domain.study.StudyStreak
import com.uit.vocabbuilder.reminder.ReminderScheduler
import com.uit.vocabbuilder.tts.TtsManager
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class VocabApp : Application() {
    // DI thủ công đơn giản; có thể thay bằng Hilt sau.

    /** Chỉ để bộ nạp dữ liệu demo (src/debug) dùng chung kết nối; màn hình luôn đi qua repository. */
    internal lateinit var database: AppDatabase
        private set

    /** Bản cũ, UI hiện còn dùng; bỏ khi các màn chuyển sang interface trong domain. */
    lateinit var repository: WordRepository
        private set
    lateinit var savedWordRepository: SavedWordRepository
        private set
    lateinit var searchHistoryRepository: SearchHistoryRepository
        private set
    lateinit var quizRepository: QuizRepository
        private set
    lateinit var deckRepository: DeckRepository
        private set
    lateinit var backupRepository: BackupRepository
        private set
    lateinit var progressRepository: ProgressRepository
        private set
    lateinit var tts: TtsManager
        private set
    lateinit var studyStreak: StudyStreak
        private set
    lateinit var settingsRepository: SettingsRepository
        private set

    // Timeout rõ ràng để mạng treo báo lỗi (LookupError.Network) thay vì chờ vô hạn.
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api: DictionaryApi by lazy { retrofit(DictionaryApi.BASE_URL).create(DictionaryApi::class.java) }

    val suggestionRepository: WordSuggestionRepository by lazy {
        WordSuggestionRepositoryImpl(retrofit(SuggestionApi.BASE_URL).create(SuggestionApi::class.java))
    }

    lateinit var dictionaryRepository: DictionaryRepository
        private set

    val phraseRepository: PhraseRepository by lazy {
        PhraseRepositoryImpl(retrofit(SuggestionApi.BASE_URL).create(PhraseApi::class.java))
    }

    val translationRepository: TranslationRepository by lazy {
        TranslationRepositoryImpl(retrofit(TranslationApi.BASE_URL).create(TranslationApi::class.java))
    }

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.create(this)
        database = db
        repository = WordRepository(api, db.wordDao())
        dictionaryRepository = CachedDictionaryRepository(DictionaryRepositoryImpl(api), db.wordCacheDao())
        savedWordRepository = SavedWordRepositoryImpl(db.wordDao())
        searchHistoryRepository = SearchHistoryRepositoryImpl(db.searchHistoryDao())
        quizRepository = QuizRepositoryImpl(db.quizDao())
        deckRepository = DeckRepositoryImpl(db.deckDao())
        backupRepository = BackupRepositoryImpl(db.backupDao())
        progressRepository = ProgressRepositoryImpl(db.progressDao())
        settingsRepository = PrefsSettingsRepository(getSharedPreferences("settings", MODE_PRIVATE))
        tts = TtsManager(this) { settingsRepository.settings.value }
        ReminderScheduler.ensureScheduled(this, settingsRepository.settings.value)
        studyStreak = PrefsStudyStreak(getSharedPreferences("study_streak", MODE_PRIVATE))
    }
}
