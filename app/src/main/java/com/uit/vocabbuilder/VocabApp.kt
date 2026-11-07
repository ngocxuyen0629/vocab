package com.uit.vocabbuilder

import android.app.Application
import com.uit.vocabbuilder.data.repository.WordRepository
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.tts.TtsManager
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class VocabApp : Application() {
    // DI thủ công đơn giản; có thể thay bằng Hilt sau.
    lateinit var repository: WordRepository
        private set
    lateinit var tts: TtsManager
        private set

    override fun onCreate() {
        super.onCreate()
        val api = Retrofit.Builder()
            .baseUrl(DictionaryApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DictionaryApi::class.java)
        repository = WordRepository(api, AppDatabase.create(this).wordDao())
        tts = TtsManager(this)
    }
}
