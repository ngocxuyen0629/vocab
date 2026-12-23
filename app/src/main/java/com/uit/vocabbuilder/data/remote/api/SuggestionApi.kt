package com.uit.vocabbuilder.data.remote.api

import com.uit.vocabbuilder.data.remote.dto.SuggestionDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Datamuse: https://www.datamuse.com/api/ (gợi ý từ khi gõ, miễn phí, không cần khóa). */
interface SuggestionApi {
    @GET("sug")
    suspend fun suggest(@Query("s") prefix: String, @Query("max") max: Int = 8): List<SuggestionDto>

    companion object {
        const val BASE_URL = "https://api.datamuse.com/"
    }
}
