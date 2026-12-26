package com.uit.vocabbuilder.domain

/** Dịch Anh sang Việt. Trả null khi không dịch được (vd. chưa tải được gói ngôn ngữ). */
interface Translator {
    suspend fun toVietnamese(text: String): String?
}
