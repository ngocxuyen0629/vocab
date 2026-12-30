package com.uit.vocabbuilder.data.remote.dto

/** Một kết quả của Datamuse `/words`; [tags] có dạng "v", "f:3.10" (số lần gặp trên một triệu từ). */
data class PhraseDto(val word: String?, val tags: List<String>? = null)
