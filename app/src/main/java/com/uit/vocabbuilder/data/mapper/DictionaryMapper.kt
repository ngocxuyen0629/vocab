package com.uit.vocabbuilder.data.mapper

import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto

/** Chuyển kết quả API thành thẻ từ để lưu (lấy nghĩa đầu tiên). */
fun DictionaryEntryDto.toSavedWord(): SavedWord? {
    val meaning = meanings?.firstOrNull { !it.definitions.isNullOrEmpty() } ?: return null
    val def = meaning.definitions!!.first()
    return SavedWord(
        word = word,
        phonetic = phonetic ?: phonetics?.firstOrNull { !it.text.isNullOrBlank() }?.text,
        partOfSpeech = meaning.partOfSpeech,
        definition = def.definition ?: return null,
        example = def.example,
        audioUrl = phonetics?.firstOrNull { !it.audio.isNullOrBlank() }?.audio,
    )
}
