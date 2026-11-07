package com.uit.vocabbuilder.data.remote.api

import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import retrofit2.http.GET
import retrofit2.http.Path

/** Free Dictionary API: https://dictionaryapi.dev/ */
interface DictionaryApi {
    @GET("api/v2/entries/en/{word}")
    suspend fun lookup(@Path("word") word: String): List<DictionaryEntryDto>

    companion object {
        const val BASE_URL = "https://api.dictionaryapi.dev/"
    }
}
