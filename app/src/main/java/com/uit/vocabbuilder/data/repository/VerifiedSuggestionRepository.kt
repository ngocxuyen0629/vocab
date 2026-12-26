package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import com.uit.vocabbuilder.domain.repository.WordSuggestionRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Chỉ giữ gợi ý mà từ điển tra ra được, để bấm vào không gặp "Không tìm thấy". Nguồn gợi ý (Datamuse)
 * và từ điển là hai kho từ khác nhau nên phải hỏi lại từng từ; hỏi song song và nhớ câu trả lời.
 *
 * [dictionary] nên là bản không ghi đệm Room, kẻo các từ chỉ mới được gợi ý đẩy mất từ đã tra.
 */
class VerifiedSuggestionRepository(
    private val source: WordSuggestionRepository,
    private val dictionary: DictionaryRepository,
) : WordSuggestionRepository {

    private val known = ConcurrentHashMap<String, Boolean>()

    override suspend fun suggest(prefix: String): List<String> = coroutineScope {
        source.suggest(prefix)
            .map { word -> async { word.takeIf { exists(it) } } }
            .awaitAll()
            .filterNotNull()
    }

    private suspend fun exists(word: String): Boolean {
        known[word]?.let { return it }
        // Quá lâu hoặc lỗi mạng thì chưa chắc tra được: ẩn lần này, lần sau hỏi lại.
        val result = withTimeoutOrNull(TIMEOUT_MS) { dictionary.lookup(word) } ?: return false
        val found = result is LookupResult.Found
        if (found || result == LookupResult.Failed(LookupError.NotFound)) known[word] = found
        return found
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
