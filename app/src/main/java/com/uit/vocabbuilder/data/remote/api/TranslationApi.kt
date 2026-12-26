package com.uit.vocabbuilder.data.remote.api

import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import retrofit2.http.GET
import retrofit2.http.Query

/** MyMemory: miễn phí, không cần khóa, giới hạn hạn ngạch theo ngày. */
interface TranslationApi {
    @GET("get")
    suspend fun translate(
        @Query("q") text: String,
        @Query("langpair") langPair: String = "en|vi",
    ): TranslationDto

    companion object {
        const val BASE_URL = "https://api.mymemory.translated.net/"
    }
}
