package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import com.uit.vocabbuilder.domain.model.TranslationResult
import com.uit.vocabbuilder.domain.repository.TranslationRepository

class TranslationRepositoryImpl(
    private val api: TranslationApi,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : TranslationRepository {

    // Bản dịch của một từ không đổi nên nhớ trong phiên để mở lại không tốn hạn ngạch.
    private val memo = LinkedHashMap<String, String>()

    override suspend fun toVietnamese(word: String): TranslationResult {
        val key = word.trim().lowercase()
        if (key.isEmpty()) return TranslationResult.Unavailable
        synchronized(memo) { memo[key] }?.let { return TranslationResult.Found(it) }

        val translated = logger.guard("Không dịch được '$key'", null) { usable(api.translate(key), key) }
            ?: return TranslationResult.Unavailable
        synchronized(memo) {
            memo[key] = translated
            if (memo.size > MEMO_LIMIT) memo.remove(memo.keys.first())
        }
        return TranslationResult.Found(translated)
    }

    /** Bản dịch dùng được, hoặc null nếu API báo lỗi/hết hạn ngạch/trả lại đúng từ gốc. */
    private fun usable(dto: TranslationDto, key: String): String? {
        val status = dto.responseStatus?.let { runCatching { it.asString.trim().toInt() }.getOrNull() }
        if (status != null && status != 200) return null
        val text = dto.responseData?.translatedText?.trim().orEmpty()
        if (text.isEmpty() || text.startsWith("MYMEMORY WARNING", ignoreCase = true)) return null
        if (text.equals(key, ignoreCase = true)) return null
        return text
    }

    private companion object {
        const val MEMO_LIMIT = 100
    }
}
