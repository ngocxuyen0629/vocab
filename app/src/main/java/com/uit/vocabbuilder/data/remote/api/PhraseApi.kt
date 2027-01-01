package com.uit.vocabbuilder.data.remote.api

import com.uit.vocabbuilder.data.remote.dto.PhraseDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Datamuse `/words`: tìm cụm từ và từ hay đi cùng (cùng địa chỉ với [SuggestionApi]). */
interface PhraseApi {
    @GET("words")
    suspend fun words(
        /** Mẫu chính tả; "look *" trả các cụm bắt đầu bằng "look". */
        @Query("sp") spelledLike: String? = null,
        /** Danh từ hay được tính từ này bổ nghĩa ("heavy" -> "rain"). */
        @Query("rel_jja") nounsFor: String? = null,
        /** Tính từ hay bổ nghĩa cho danh từ này ("decision" -> "final"). */
        @Query("rel_jjb") adjectivesFor: String? = null,
        /** "f": kèm tần suất trong `tags`. */
        @Query("md") metadata: String? = null,
        @Query("max") max: Int = 20,
    ): List<PhraseDto>
}
