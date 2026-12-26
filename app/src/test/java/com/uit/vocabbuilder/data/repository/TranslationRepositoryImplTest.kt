package com.uit.vocabbuilder.data.repository

import com.google.gson.JsonPrimitive
import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.dto.TranslationDataDto
import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import com.uit.vocabbuilder.data.remote.dto.TranslationMatchDto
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
    fun emptyOrEchoedText_hasNoTranslation() = runTest {
        assertEquals(TranslationResult.NoTranslation, repo(FakeApi { ok("") }).toVietnamese("hello"))
        assertEquals(TranslationResult.NoTranslation, repo(FakeApi { ok(null) }).toVietnamese("hello"))
        assertEquals(TranslationResult.NoTranslation, repo(FakeApi { ok("Hello") }).toVietnamese("hello"))
        assertEquals(
            TranslationResult.NoTranslation,
            repo(FakeApi { TranslationDto(null, null) }).toVietnamese("hello"),
        )
    }

    private fun match(segment: String, translation: String, quality: Any = 74, score: Double = 0.99) =
        TranslationMatchDto(segment, translation, JsonPrimitive(quality.toString()), JsonPrimitive(score))

    private fun withMatches(top: String, vararg matches: TranslationMatchDto) = TranslationDto(
        responseData = TranslationDataDto(top),
        responseStatus = JsonPrimitive(200),
        matches = matches.toList(),
    )

    @Test
    fun offTopicSentenceFragment_isIgnoredInFavourOfTheWordItself() = runTest {
        val api = FakeApi {
            withMatches(
                "- ...kì quái ấy.",
                match("whimsical.", "- ...kì quái ấy.", quality = 0),
                match("whimsical", "khó tính", quality = 70, score = 0.85),
                match("Whimsical Wind Vane", "Whimsical Wind Vane", score = 0.66),
            )
        }
        assertEquals(TranslationResult.Found("khó tính"), repo(api).toVietnamese("whimsical"))
    }

    @Test
    fun onlyFragmentsOfOtherSentences_hasNoTranslation() = runTest {
        val api = FakeApi {
            withMatches(
                "Quán \"Tình cờ\"...",
                match("Serendipity.", "Quán \"Tình cờ\"...", quality = 0, score = 0.97),
                match("for serendipity", "cho sự may mắn", score = 0.85),
            )
        }
        assertEquals(TranslationResult.NoTranslation, repo(api).toVietnamese("serendipity"))
    }

    @Test
    fun loanWordReturnedUnchanged_hasNoTranslationAndIsRememberedSoRetryCostsNothing() = runTest {
        val api = FakeApi { withMatches("radio", match("radio", "radio", score = 1.0)) }
        val repo = repo(api)
        assertEquals(TranslationResult.NoTranslation, repo.toVietnamese("radio"))
        assertEquals(TranslationResult.NoTranslation, repo.toVietnamese("radio"))
        assertEquals(1, api.calls.size)
    }

    @Test
    fun htmlEntitiesAreDecoded() = runTest {
        val api = FakeApi {
            withMatches("x", match("ampersand", "ký hiệu &amp; (và) &lt;b&gt;thương mại&lt;/b&gt; &#38; &#x26;", quality = 0))
        }
        assertEquals(
            TranslationResult.Found("ký hiệu & (và) thương mại & &"),
            repo(api).toVietnamese("ampersand"),
        )
    }

    @Test
    fun meaningsAreRankedByMatch_andSystemPlaceholdersAreSkipped() = runTest {
        val api = FakeApi {
            withMatches(
                "ký hiệu &amp; (và)",
                match("ampersand", "ký hiệu &amp; (và)", quality = 0),
                match("ampersand", "dấu và", quality = 70, score = 0.85),
                match("ampersand", "[object HTMLTextAreaElement]", quality = 74, score = 1.0),
                match("ampersand", ".", quality = 74, score = 1.0),
            )
        }
        assertEquals(TranslationResult.Found("ký hiệu & (và); dấu và"), repo(api).toVietnamese("ampersand"))
    }

    @Test
    fun wordWithSeveralEqualMeanings_showsThemAll() = runTest {
        val api = FakeApi {
            withMatches(
                "góc lượn",
                match("bank", "góc lượn", score = 1.0),
                match("bank", ".", score = 0.99),
                match("Bank", "Ngân hàng", score = 0.98),
                match("bank", "ngân hàng", quality = 70, score = 0.5),
                match("bank", "bờ sông", quality = 70, score = 0.4),
                match("bank", "rác", quality = 0, score = 1.0),
            )
        }
        // Trùng nghĩa chỉ khác hoa/thường chỉ hiện một lần, tối đa 3 nghĩa, xếp theo độ khớp rồi chất lượng.
        assertEquals(TranslationResult.Found("góc lượn; rác; Ngân hàng"), repo(api).toVietnamese("bank"))
    }

    @Test
    fun correctMeaningRatedZeroQuality_isKeptAndOrderedByMatch() = runTest {
        // Dữ liệu thật của MyMemory cho "curious".
        val api = FakeApi {
            withMatches(
                "tò mò",
                match("curious", "kén chọn", quality = 100, score = 0.98),
                match("curious", "tò mò", quality = 0, score = 1.0),
                match("curious", "tò mò", quality = 0, score = 0.99),
            )
        }
        assertEquals(TranslationResult.Found("tò mò; kén chọn"), repo(api).toVietnamese("curious"))
    }

    @Test
    fun meaningsAlreadyJoinedInOneMatch_areSplitBeforeRemovingDuplicates() = runTest {
        val api = FakeApi {
            withMatches(
                "sách; ghi chép",
                match("book", "sách; ghi chép", score = 1.0),
                match("book", "Sách", score = 0.99),
                match("book", "đặt chỗ; Book", score = 0.98),
            )
        }
        assertEquals(TranslationResult.Found("sách; ghi chép; đặt chỗ"), repo(api).toVietnamese("book"))
    }

    @Test
    fun edgePunctuationIsIgnored_soAnEchoedWordHasNoTranslation() = runTest {
        val api = FakeApi { withMatches("Karaoke?", match("karaoke", "Karaoke?", score = 1.0)) }
        assertEquals(TranslationResult.NoTranslation, repo(api).toVietnamese("karaoke"))
        val api2 = FakeApi { withMatches("x", match("hello", "Xin chào!", score = 1.0)) }
        assertEquals(TranslationResult.Found("Xin chào"), repo(api2).toVietnamese("hello"))
    }

    @Test
    fun echoedWordWithStrayPunctuation_isNotAMeaning_andAccentsAreComparedByContent() = runTest {
        val api = FakeApi {
            withMatches(
                "sách",
                match("book", "sách", score = 1.0),
                match("book", "ghi chép", score = 0.99),
                // "Sách" viết bằng chữ a + dấu rời (NFD): vẫn là nghĩa trùng với "sách".
                match("book", "Sa\u0301ch", score = 0.98),
                match("book", "} Book;", score = 0.97),
            )
        }
        assertEquals(TranslationResult.Found("sách; ghi chép"), repo(api).toVietnamese("book"))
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
