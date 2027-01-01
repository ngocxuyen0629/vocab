package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.PhraseApi
import com.uit.vocabbuilder.data.remote.dto.PhraseDto
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PhraseRepositoryImplTest {

    private fun api(block: (sp: String?, jja: String?, jjb: String?) -> List<PhraseDto>) = object : PhraseApi {
        override suspend fun words(spelledLike: String?, nounsFor: String?, adjectivesFor: String?, metadata: String?, max: Int) =
            block(spelledLike, nounsFor, adjectivesFor)
    }

    private fun repo(api: PhraseApi) = PhraseRepositoryImpl(api, logger = { _, _ -> })

    @Test
    fun `puts particle phrases first and adds collocations for nouns`() = runTest {
        val api = api { sp, _, jjb ->
            when {
                sp != null -> listOf(PhraseDto("look daggers", listOf("f:9.0")), PhraseDto("look at", listOf("v", "f:80.0")))
                jjb != null -> listOf(PhraseDto("new"))
                else -> error("unexpected")
            }
        }
        assertEquals(listOf("look at", "look daggers", "new look"), repo(api).phrases("Look", setOf("noun", "verb")))
    }

    @Test
    fun `one failing source keeps the others and bad input is ignored`() = runTest {
        val api = api { sp, _, _ -> if (sp != null) throw IOException() else listOf(PhraseDto("rain")) }
        assertEquals(listOf("heavy rain"), repo(api).phrases("heavy", setOf("adjective")))
        assertEquals(emptyList<String>(), repo(api).phrases("123", setOf("adjective")))
    }
}
