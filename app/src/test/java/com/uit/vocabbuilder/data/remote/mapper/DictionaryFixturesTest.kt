package com.uit.vocabbuilder.data.remote.mapper

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chạy mapper trên phản hồi thật của Free Dictionary API (lưu ở src/test/resources/dictionary,
 * lấy ngày 24/11/2026). Xem docs/api-verification.md.
 */
class DictionaryFixturesTest {

    private val listType = object : TypeToken<List<DictionaryEntryDto>>() {}.type

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("dictionary/$name")) { "missing fixture $name" }
            .readText(Charsets.UTF_8)

    private fun parse(name: String): List<DictionaryEntryDto> = Gson().fromJson(read(name), listType)

    @Test
    fun `hello - valid word keeps text, phonetic and three meanings`() {
        val detail = parse("hello.json").toWordDetail()!!
        assertEquals("hello", detail.text)
        // Phonetic đầu tiên trong JSON không có "text"; mapper phải lấy phần tử có text.
        assertEquals("/həˈləʊ/", detail.phonetic)
        assertEquals(listOf("noun", "verb", "interjection"), detail.meanings.map { it.partOfSpeech })
    }

    @Test
    fun `run - word with many meanings has no blank definition`() {
        val detail = parse("run.json").toWordDetail()!!
        assertEquals("run", detail.text)
        assertTrue(detail.meanings.size >= 4)
        assertTrue(detail.meanings.flatMap { it.definitions }.all { it.text.isNotBlank() })
    }

    @Test
    fun `not found body is an object, not a list - status code must be checked first`() {
        // Với 404 API trả một object {"title", "message", "resolution"}; parse như list sẽ lỗi,
        // nên DictionaryRepositoryImpl phải bắt HttpException 404 trước khi đến bước parse.
        assertNotNull(read("not-found.json"))
        try {
            parse("not-found.json")
            throw AssertionError("expected JsonSyntaxException")
        } catch (_: JsonSyntaxException) {
            // đúng như mong đợi
        }
    }
}
