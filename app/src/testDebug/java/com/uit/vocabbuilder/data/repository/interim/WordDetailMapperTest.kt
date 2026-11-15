package com.uit.vocabbuilder.data.repository.interim

import com.uit.vocabbuilder.data.remote.dto.DefinitionDto
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.data.remote.dto.MeaningDto
import com.uit.vocabbuilder.data.remote.dto.PhoneticDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordDetailMapperTest {

    @Test
    fun `empty response maps to null`() {
        assertNull(emptyList<DictionaryEntryDto>().toWordDetail())
    }

    @Test
    fun `merges entries, drops blank definitions and falls back to phonetics text`() {
        val entries = listOf(
            DictionaryEntryDto(
                word = "bank",
                phonetic = null,
                phonetics = listOf(PhoneticDto(text = "", audio = "a.mp3"), PhoneticDto(text = "/bæŋk/", audio = null)),
                meanings = listOf(
                    MeaningDto("noun", listOf(DefinitionDto("land beside a river", " "), DefinitionDto(null, "x"))),
                    MeaningDto("verb", emptyList()),
                ),
            ),
            DictionaryEntryDto(
                word = "bank",
                phonetic = null,
                phonetics = null,
                meanings = listOf(MeaningDto("noun", listOf(DefinitionDto("a financial institution", null)))),
            ),
        )

        val detail = entries.toWordDetail()!!

        assertEquals("bank", detail.text)
        assertEquals("/bæŋk/", detail.phonetic)
        assertEquals(2, detail.meanings.size)
        assertEquals("land beside a river", detail.meanings[0].definitions.single().text)
        assertNull(detail.meanings[0].definitions.single().example)
        assertEquals("a financial institution", detail.meanings[1].definitions.single().text)
    }
}
