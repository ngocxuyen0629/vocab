package com.uit.vocabbuilder.data.remote.mapper

import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.WordDetail

/**
 * API trả nhiều entry cho cùng một từ; gộp nghĩa của tất cả entry, bỏ định nghĩa rỗng.
 * Trả null nếu không có entry nào.
 */
fun List<DictionaryEntryDto>.toWordDetail(): WordDetail? {
    val first = firstOrNull() ?: return null
    val phonetic = firstNotNullOfOrNull { e ->
        e.phonetic?.takeIf { it.isNotBlank() }
            ?: e.phonetics?.firstNotNullOfOrNull { p -> p.text?.takeIf { it.isNotBlank() } }
    }
    val meanings = flatMap { it.meanings.orEmpty() }.mapNotNull { m ->
        val defs = m.definitions.orEmpty().mapNotNull { d ->
            d.definition?.takeIf { it.isNotBlank() }
                ?.let { Definition(text = it, example = d.example?.takeIf { ex -> ex.isNotBlank() }) }
        }
        if (defs.isEmpty()) null else Meaning(m.partOfSpeech?.takeIf { it.isNotBlank() }, defs)
    }
    return WordDetail(text = first.word, phonetic = phonetic, meanings = meanings)
}
