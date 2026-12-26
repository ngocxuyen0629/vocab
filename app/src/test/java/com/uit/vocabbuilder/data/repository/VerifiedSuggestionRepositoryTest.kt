package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class VerifiedSuggestionRepositoryTest {
    private val source = object : WordSuggestionRepository {
        override suspend fun suggest(prefix: String) = listOf("apple", "applejack", "applet")
    }
    private val asked = mutableListOf<String>()
    private var offline = false
    private val dictionary = object : DictionaryRepository {
        override suspend fun lookup(word: String): LookupResult {
            asked += word
            return when {
                offline -> LookupResult.Failed(LookupError.Network)
                word == "applejack" -> LookupResult.Failed(LookupError.NotFound)
                else -> LookupResult.Found(WordDetail(word, null, emptyList()))
            }
        }
    }
    private val repo = VerifiedSuggestionRepository(source, dictionary)

    @Test
    fun `keeps only words the dictionary knows and remembers the answers`() = runTest {
        assertEquals(listOf("apple", "applet"), repo.suggest("app"))
        assertEquals(listOf("apple", "applet"), repo.suggest("appl"))
        assertEquals(3, asked.size)
    }

    @Test
    fun `network failure is not remembered`() = runTest {
        offline = true
        assertEquals(emptyList<String>(), repo.suggest("app"))
        offline = false
        assertEquals(listOf("apple", "applet"), repo.suggest("app"))
    }
}
