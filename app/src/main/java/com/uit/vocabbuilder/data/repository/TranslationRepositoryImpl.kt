package com.uit.vocabbuilder.data.repository

import com.google.gson.JsonElement
import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import com.uit.vocabbuilder.data.remote.dto.TranslationMatchDto
import com.uit.vocabbuilder.domain.model.TranslationResult
import com.uit.vocabbuilder.domain.repository.TranslationRepository

class TranslationRepositoryImpl(
    private val api: TranslationApi,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
) : TranslationRepository {

    // Bản dịch của một từ không đổi nên nhớ trong phiên (kể cả "không có bản dịch") để mở lại không tốn hạn ngạch.
    private val memo = LinkedHashMap<String, TranslationResult>()

    override suspend fun toVietnamese(word: String): TranslationResult {
        val key = word.trim().lowercase()
        if (key.isEmpty()) return TranslationResult.Unavailable
        synchronized(memo) { memo[key] }?.let { return it }

        val result = logger.guard<TranslationResult>("Không dịch được '$key'", TranslationResult.Unavailable) {
            interpret(api.translate(key), key)
        }
        if (result != TranslationResult.Unavailable) {
            synchronized(memo) {
                memo[key] = result
                if (memo.size > MEMO_LIMIT) memo.remove(memo.keys.first())
            }
        }
        return result
    }

    private fun interpret(dto: TranslationDto, key: String): TranslationResult {
        val status = dto.responseStatus?.let { runCatching { it.asString.trim().toInt() }.getOrNull() }
        if (status != null && status != 200) return TranslationResult.Unavailable
        val quotaHit = dto.responseData?.translatedText.orEmpty().startsWith("MYMEMORY WARNING", ignoreCase = true)
        if (quotaHit) return TranslationResult.Unavailable

        // `responseData` chỉ là ứng viên đứng đầu và hay là mẩu câu lạc đề ("bank" -> "góc lượn" thì khó tránh,
        // nhưng "serendipity" -> "Quán "Tình cờ"..." thì lọc được): chọn lại trong `matches`.
        val candidates = dto.matches.orEmpty()
            .filter { it.segment.sameWord(key) }
            .mapNotNull { m -> clean(m.translation)?.let { it to m } }
            .filter { (text, _) -> !text.equals(key, ignoreCase = true) }
        val best = candidates.maxWithOrNull(
            compareBy<Pair<String, TranslationMatchDto>> { it.second.quality.number() }
                .thenBy { it.second.match.number() }
                .thenBy { it.second.usageCount.number() },
        )
        if (best != null) return TranslationResult.Found(best.first)

        // Không có `matches` (định dạng cũ) thì dùng bản dịch chính nếu nó sạch.
        if (dto.matches.isNullOrEmpty()) {
            val text = clean(dto.responseData?.translatedText)
            if (text != null && !text.equals(key, ignoreCase = true)) return TranslationResult.Found(text)
        }
        return TranslationResult.NoTranslation
    }

    /** Giải mã HTML, bỏ thẻ; null nếu còn rác (rỗng, không có chữ, dấu hiệu lỗi của hệ thống dịch). */
    private fun clean(raw: String?): String? {
        val text = decodeHtml(raw.orEmpty()).replace(Regex("<[^>]*>"), "").trim()
        if (text.none { it.isLetter() }) return null
        if (text.startsWith("[object ", ignoreCase = true)) return null
        return text
    }

    /** Đúng từ đang tra, không kèm dấu câu hay chữ khác ("Serendipity." là câu thoại phim, không phải nghĩa của từ). */
    private fun String?.sameWord(key: String) = this != null && trim().equals(key, ignoreCase = true)

    private fun JsonElement?.number(): Double =
        this?.let { runCatching { it.asString.trim().toDouble() }.getOrNull() } ?: 0.0

    private companion object {
        const val MEMO_LIMIT = 100

        val NUMERIC_ENTITY = Regex("&#(x[0-9a-fA-F]+|[0-9]+);")
        val NAMED_ENTITIES = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

        /** Thuần Kotlin để chạy được trong unit test thường (android.text.Html không có ở đó). */
        fun decodeHtml(s: String): String {
            if ('&' !in s) return s
            val numeric = NUMERIC_ENTITY.replace(s) { m ->
                val body = m.groupValues[1]
                val code = if (body.startsWith("x", ignoreCase = true)) body.drop(1).toIntOrNull(16) else body.toIntOrNull()
                code?.takeIf { it in 1..0x10FFFF }?.let { String(Character.toChars(it)) } ?: m.value
            }
            return Regex("&([a-zA-Z]+);").replace(numeric) { NAMED_ENTITIES[it.groupValues[1]] ?: it.value }
        }
    }
}
