package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.remote.api.SuggestionApi
import com.uit.vocabbuilder.data.remote.dto.SuggestionDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class WordSuggestionRepositoryImplTest {

    private class FakeApi(private val block: suspend (String) -> List<SuggestionDto>) : SuggestionApi {
        val prefixes = mutableListOf<String>()
        override suspend fun suggest(prefix: String, max: Int): List<SuggestionDto> {
            prefixes += prefix
            return block(prefix)
        }
    }

    private val logger = RecordingLogger()

    @Test
    fun mapsCleansAndDeduplicatesResults() = runTest {
        val api = FakeApi {
            listOf(SuggestionDto("Hello"), SuggestionDto("hello"), SuggestionDto(" help "), SuggestionDto(null), SuggestionDto("h3llo"))
        }
        assertEquals(listOf("hello", "help"), WordSuggestionRepositoryImpl(api, logger).suggest("  HEL "))
        assertEquals(listOf("hel"), api.prefixes)
    }

    @Test
    fun tooShortOrInvalidPrefix_doesNotCallApi() = runTest {
        val api = FakeApi { emptyList() }
        val repo = WordSuggestionRepositoryImpl(api, logger)
        listOf("", " ", "h", "he1", "héllo", "a".repeat(31)).forEach { assertTrue(repo.suggest(it).isEmpty()) }
        assertTrue(api.prefixes.isEmpty())
    }

    @Test
    fun networkError_givesEmptyListAndIsLogged() = runTest {
        val repo = WordSuggestionRepositoryImpl(FakeApi { throw IOException("offline") }, logger)
        assertTrue(repo.suggest("hello").isEmpty())
        assertEquals(1, logger.errors.size)
    }

    @Test
    fun cancellation_isRethrown() = runTest {
        val repo = WordSuggestionRepositoryImpl(FakeApi { throw CancellationException("cancelled") }, logger)
        try {
            repo.suggest("hello")
            fail("expected CancellationException")
        } catch (e: CancellationException) {
            assertTrue(logger.errors.isEmpty())
        }
    }
}
