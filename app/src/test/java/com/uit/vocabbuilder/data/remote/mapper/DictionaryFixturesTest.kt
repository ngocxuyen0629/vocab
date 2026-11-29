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
        // Nhóm từ loại lặp (verb) được giữ nguyên, không gộp.
        assertEquals(listOf("verb", "noun", "verb", "adjective"), detail.meanings.map { it.partOfSpeech })
        assertTrue(detail.meanings.flatMap { it.definitions }.all { it.text.isNotBlank() })
    }

    @Test
    fun `documents that the 404 body is an object, not a list`() {
        // Chỉ ghi lại dạng body. Retrofit ném HttpException trước khi converter đọc body 404,
        // nên test này không đi qua code app; việc 404 -> NotFound do DictionaryRepositoryImplTest kiểm tra.
        assertNotNull(read("not-found.json"))
        try {
            parse("not-found.json")
            throw AssertionError("expected JsonSyntaxException")
        } catch (_: JsonSyntaxException) {
            // đúng như mong đợi
        }
    }
}
