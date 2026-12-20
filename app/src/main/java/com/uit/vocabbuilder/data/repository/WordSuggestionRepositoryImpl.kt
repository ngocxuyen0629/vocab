package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.SuggestionApi
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import kotlinx.coroutines.CancellationException

class WordSuggestionRepositoryImpl(
    private val api: SuggestionApi,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : WordSuggestionRepository {

    override suspend fun suggest(prefix: String): List<String> {
        val key = prefix.trim().lowercase()
        if (key.length < MIN_PREFIX || key.length > MAX_PREFIX || !PREFIX_PATTERN.matches(key)) return emptyList()
        return try {
            api.suggest(key, MAX_RESULTS)
                .mapNotNull { it.word?.trim()?.lowercase()?.takeIf(String::isNotEmpty) }
                .filter { PREFIX_PATTERN.matches(it) }
                .distinct()
                .take(MAX_RESULTS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.log("suggest failed", e)
            emptyList()
        }
    }

    companion object {
        const val MIN_PREFIX = 2
        const val MAX_PREFIX = 30
        const val MAX_RESULTS = 8
        private val PREFIX_PATTERN = Regex("""^[a-z][a-z '-]*$""")
    }
}
