package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.PhraseApi
import com.uit.vocabbuilder.data.remote.dto.PhraseDto
import com.uit.vocabbuilder.domain.repository.PhraseRepository

class PhraseRepositoryImpl(
    private val api: PhraseApi,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : PhraseRepository {

    override suspend fun phrases(word: String, partsOfSpeech: Set<String>): List<String> {
        val key = word.trim().lowercase()
        if (!WORD_PATTERN.matches(key)) return emptyList()

        // Mỗi nguồn lỗi riêng thì vẫn giữ kết quả của nguồn còn lại.
        val expressions = fetch(key) { api.words(spelledLike = "$key *", metadata = "f") }
            .mapNotNull { dto -> dto.text()?.takeIf { it.startsWith("$key ") }?.let { it to dto.frequency() } }
            // Cụm đi với giới từ / tiểu từ lên trước (hữu ích nhất khi học), trong đó cụm hay gặp đứng đầu.
            .sortedWith(
                compareByDescending<Pair<String, Double>> { it.first.substringAfterLast(' ') in PARTICLES }
                    .thenByDescending { it.second },
            )
            .map { it.first }
            .take(MAX_EXPRESSIONS)

        val collocations = buildList {
            if ("noun" in partsOfSpeech) {
                addAll(fetch(key) { api.words(adjectivesFor = key) }.mapNotNull { it.text() }.map { "$it $key" })
            }
            if ("adjective" in partsOfSpeech) {
                addAll(fetch(key) { api.words(nounsFor = key) }.mapNotNull { it.text() }.map { "$key $it" })
            }
        }
        return (expressions + collocations).distinct().take(MAX_PHRASES)
    }

    private suspend fun fetch(key: String, call: suspend () -> List<PhraseDto>): List<PhraseDto> =
        logger.guard("Không lấy được cụm từ của '$key'", emptyList()) { call() }

    private fun PhraseDto.text(): String? =
        word?.trim()?.lowercase()?.takeIf { WORD_PATTERN.matches(it) }

    private fun PhraseDto.frequency(): Double =
        tags?.firstNotNullOfOrNull { it.removePrefix("f:").takeIf { v -> v != it }?.toDoubleOrNull() } ?: 0.0

    companion object {
        const val MAX_EXPRESSIONS = 5
        const val MAX_PHRASES = 8
        private val WORD_PATTERN = Regex("""^[a-z][a-z '-]*$""")
        private val PARTICLES = setOf(
            "about", "after", "against", "at", "away", "back", "by", "down", "for", "forward", "from", "in",
            "into", "of", "off", "on", "out", "over", "through", "to", "up", "upon", "with",
        )
    }
}
