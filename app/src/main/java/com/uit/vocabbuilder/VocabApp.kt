package com.uit.vocabbuilder

import android.app.Application
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.repository.AppRepositories
import com.uit.vocabbuilder.data.repository.QuizRepositoryImpl
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import com.uit.vocabbuilder.data.repository.SearchHistoryRepositoryImpl
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.QuizRepository
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import com.uit.vocabbuilder.domain.repository.SearchHistoryRepository
import com.uit.vocabbuilder.tts.TtsManager
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class VocabApp : Application() {
    // DI thủ công đơn giản; có thể thay bằng Hilt sau.

    /** Bản cũ, UI hiện còn dùng; bỏ khi các màn chuyển sang interface trong domain. */
    lateinit var repository: WordRepository
        private set
    lateinit var savedWordRepository: SavedWordRepository
        private set
    lateinit var searchHistoryRepository: SearchHistoryRepository
        private set
    lateinit var quizRepository: QuizRepository
        private set
    lateinit var tts: TtsManager
        private set

    private val api: DictionaryApi by lazy {
        Retrofit.Builder()
            .baseUrl(DictionaryApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DictionaryApi::class.java)
    }

    /**
     * Tạo lúc dùng lần đầu (khi mở màn Chi tiết), không phải lúc khởi động: bản release chưa có
     * DictionaryRepository chính thức nên dừng bằng TODO, nhưng chỉ khi tra từ; các tab khác vẫn chạy.
     */
    val dictionaryRepository: DictionaryRepository by lazy { AppRepositories.dictionary(api) }

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.create(this)
        repository = WordRepository(api, db.wordDao())
        savedWordRepository = SavedWordRepositoryImpl(db.wordDao())
        searchHistoryRepository = SearchHistoryRepositoryImpl(db.searchHistoryDao())
        quizRepository = QuizRepositoryImpl(db.quizDao())
        tts = TtsManager(this)
    }
}
