package com.uit.vocabbuilder.data.repository

import com.google.gson.JsonSyntaxException
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.dto.DefinitionDto
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.data.remote.dto.MeaningDto
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException

class DictionaryRepositoryImplTest {

    private class FakeApi(private val block: suspend (String) -> List<DictionaryEntryDto>) : DictionaryApi {
        var lastWord: String? = null
        override suspend fun lookup(word: String): List<DictionaryEntryDto> {
            lastWord = word
            return block(word)
        }
    }

    private fun httpError(code: Int) =
        HttpException(Response.error<Any>(code, "{}".toResponseBody("application/json".toMediaType())))

    private fun failedWith(api: DictionaryApi, word: String = "hello"): LookupError {
        val result = runBlocking { DictionaryRepositoryImpl(api).lookup(word) }
        return (result as LookupResult.Failed).error
    }

    private val hello = DictionaryEntryDto(
        word = "hello",
        phonetic = "/həˈləʊ/",
        phonetics = null,
        meanings = listOf(MeaningDto("noun", listOf(DefinitionDto("a greeting", "hello there")))),
    )

    @Test
    fun lookup_found_mapsAndNormalizesKey() = runTest {
        val api = FakeApi { listOf(hello) }

        val result = DictionaryRepositoryImpl(api).lookup("  Hello ")

        assertEquals("hello", api.lastWord)
        val detail = (result as LookupResult.Found).detail
        assertEquals("hello", detail.text)
        assertEquals("a greeting", detail.meanings.single().definitions.single().text)
    }

    @Test
    fun lookup_blankWord_isNotFoundWithoutCallingApi() = runTest {
        val api = FakeApi { fail("không được gọi API"); emptyList() }

        val result = DictionaryRepositoryImpl(api).lookup("   ")

        assertEquals(LookupResult.Failed(LookupError.NotFound), result)
    }

    @Test
    fun lookup_emptyList_isNotFound() {
        assertEquals(LookupError.NotFound, failedWith(FakeApi { emptyList() }))
    }

    @Test
    fun lookup_http404_isNotFound() {
        assertEquals(LookupError.NotFound, failedWith(FakeApi { throw httpError(404) }))
    }

    @Test
    fun lookup_otherHttpError_isServerWithCode() {
        assertEquals(LookupError.Server(503), failedWith(FakeApi { throw httpError(503) }))
    }

    @Test
    fun lookup_ioException_isNetwork() {
        assertEquals(LookupError.Network, failedWith(FakeApi { throw IOException("no route") }))
    }

    @Test
    fun lookup_timeout_isNetwork() {
        assertEquals(LookupError.Network, failedWith(FakeApi { throw SocketTimeoutException() }))
    }

    @Test
    fun lookup_malformedJson_isUnknown() {
        assertEquals(LookupError.Unknown, failedWith(FakeApi { throw JsonSyntaxException("bad json") }))
    }

    /** Đi qua Retrofit + Gson thật; chỉ thay mạng bằng phản hồi HTTP 200 có sẵn. */
    private fun apiReturning(body: String): DictionaryApi {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            okhttp3.Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        return Retrofit.Builder()
            .baseUrl(DictionaryApi.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DictionaryApi::class.java)
    }

    @Test
    fun lookup_htmlPageWithStatus200_isUnknownNotNetwork() {
        assertEquals(LookupError.Unknown, failedWith(apiReturning("<html><body>Sign in to Wi-Fi</body></html>")))
    }

    @Test
    fun lookup_truncatedJson_isUnknownNotNetwork() {
        assertEquals(LookupError.Unknown, failedWith(apiReturning("""[{"word":"hel""")))
    }

    @Test
    fun lookup_cancellation_isRethrown() = runTest {
        val api = FakeApi { throw CancellationException("cancelled") }
        try {
            DictionaryRepositoryImpl(api).lookup("hello")
            fail("phải ném CancellationException")
        } catch (e: CancellationException) {
            assertTrue(true)
        }
    }
}
