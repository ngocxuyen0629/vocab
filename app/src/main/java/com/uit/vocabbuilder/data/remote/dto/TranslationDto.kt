package com.uit.vocabbuilder.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** Phản hồi của MyMemory: https://mymemory.translated.net/doc/spec.php */
data class TranslationDto(
    val responseData: TranslationDataDto?,
    /** Số (200) hoặc chuỗi ("403") tùy tình huống nên giữ dạng thô. */
    val responseStatus: JsonElement?,
    /** Các bản dịch ứng viên, mỗi cái kèm nguồn và điểm chất lượng. */
    val matches: List<TranslationMatchDto>? = null,
)

data class TranslationDataDto(val translatedText: String?)

data class TranslationMatchDto(
    val segment: String?,
    val translation: String?,
    /** Điểm chất lượng 0-100, lúc là số lúc là chuỗi. */
    val quality: JsonElement? = null,
    /** Độ khớp 0-1, lúc là số lúc là chuỗi. */
    val match: JsonElement? = null,
    @SerializedName("usage-count") val usageCount: JsonElement? = null,
)
