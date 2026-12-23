package com.uit.vocabbuilder.data.remote.dto

import com.google.gson.JsonElement

/** Phản hồi của MyMemory: https://mymemory.translated.net/doc/spec.php */
data class TranslationDto(
    val responseData: TranslationDataDto?,
    /** Số (200) hoặc chuỗi ("403") tùy tình huống nên giữ dạng thô. */
    val responseStatus: JsonElement?,
)

data class TranslationDataDto(val translatedText: String?)
