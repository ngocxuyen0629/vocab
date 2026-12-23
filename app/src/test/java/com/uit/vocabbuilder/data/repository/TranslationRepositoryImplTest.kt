package com.uit.vocabbuilder.data.repository

import com.google.gson.JsonPrimitive
import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.dto.TranslationDataDto
import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import com.uit.vocabbuilder.domain.model.TranslationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class TranslationRepositoryImplTest {

    private class FakeApi(private val block: suspend (String) -> TranslationDto) : TranslationApi {
        val calls = mutableListOf<Pair<String, String>>()
        override suspend fun translate(text: String, langPair: String): TranslationDto {
            calls += text to langPair
            return block(text)
        }
    }

    private fun ok(text: String?, status: Any = 200) = TranslationDto(
        responseData = TranslationDataDto(text),
        responseStatus = when (status) {
            is Number -> JsonPrimitive(status)
            else -> JsonPrimitive(status.toString())
        },
    )

    private val logged = mutableListOf<String>()
    private fun repo(api: TranslationApi) = TranslationRepositoryImpl(api) { m, _ -> logged += m }

    @Test
    fun found_trimsAndNormalizesWordAndUsesEnToVi() = runTest {
        val api = FakeApi { ok("xin chào") }
        assertEquals(TranslationResult.Found("xin chào"), repo(api).toVietnamese("  Hello "))
        assertEquals(listOf("hello" to "en|vi"), api.calls)
    }

    @Test
    fun secondLookupOfSameWordIsServedFromMemory() = runTest {
        val api = FakeApi { ok("xin chào") }
        val repo = repo(api)
        repo.toVietnamese("hello")
        assertEquals(TranslationResult.Found("xin chào"), repo.toVietnamese("HELLO"))
        assertEquals(1, api.calls.size)
    }

    @Test
    fun blankWord_isUnavailableWithoutCallingApi() = runTest {
        val api = FakeApi { ok("x") }
        assertEquals(TranslationResult.Unavailable, repo(api).toVietnamese("   "))
        assertTrue(api.calls.isEmpty())
    }

    @Test
    fun networkError_isUnavailableAndLogged() = runTest {
        val repo = repo(FakeApi { throw IOException("offline") })
        assertEquals(TranslationResult.Unavailable, repo.toVietnamese("hello"))
        assertEquals(1, logged.size)
    }

    @Test
    fun failedResultIsNotRemembered() = runTest {
        var fail = true
        val repo = repo(FakeApi { if (fail) throw IOException() else ok("xin chào") })
        assertEquals(TranslationResult.Unavailable, repo.toVietnamese("hello"))
        fail = false
        assertEquals(TranslationResult.Found("xin chào"), repo.toVietnamese("hello"))
    }

    @Test
    fun quotaWarning_isUnavailable() = runTest {
        val warning = "MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS FOR TODAY."
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok(warning, 429) }).toVietnamese("hello"))
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok(warning) }).toVietnamese("hello"))
    }

    @Test
    fun stringStatusOtherThan200_isUnavailable() = runTest {
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok("x", "403") }).toVietnamese("hello"))
    }

    @Test
    fun emptyOrEchoedText_isUnavailable() = runTest {
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok("") }).toVietnamese("hello"))
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok(null) }).toVietnamese("hello"))
        assertEquals(TranslationResult.Unavailable, repo(FakeApi { ok("Hello") }).toVietnamese("hello"))
        assertEquals(
            TranslationResult.Unavailable,
            repo(FakeApi { TranslationDto(null, null) }).toVietnamese("hello"),
        )
    }

    @Test
    fun cancellation_isNotSwallowed() = runTest {
        try {
            repo(FakeApi { throw CancellationException("stop") }).toVietnamese("hello")
            fail("expected CancellationException")
        } catch (_: CancellationException) {
        }
    }
}
