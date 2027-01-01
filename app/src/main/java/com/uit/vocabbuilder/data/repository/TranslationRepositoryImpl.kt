package com.uit.vocabbuilder.data.repository

import com.google.gson.JsonElement
import com.uit.vocabbuilder.data.remote.api.TranslationApi
import com.uit.vocabbuilder.data.remote.dto.TranslationDto
import com.uit.vocabbuilder.data.remote.dto.TranslationMatchDto
import com.uit.vocabbuilder.domain.model.TranslationResult
import com.uit.vocabbuilder.domain.repository.TranslationRepository
import java.text.Normalizer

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
        if (result != TranslationResult.Unavailable) remember(key, result)
        return result
    }

    override suspend fun sentenceToVietnamese(sentence: String): TranslationResult {
        val text = sentence.trim()
        if (text.isEmpty() || text.toByteArray().size > MAX_QUERY_BYTES) return TranslationResult.NoTranslation
        synchronized(memo) { memo[text] }?.let { return it }

        val result = logger.guard<TranslationResult>("Không dịch được câu ví dụ", TranslationResult.Unavailable) {
            interpretSentence(api.translate(text), text)
        }
        if (result != TranslationResult.Unavailable) remember(text, result)
        return result
    }

    private fun interpretSentence(dto: TranslationDto, sentence: String): TranslationResult {
        if (!dto.isUsable()) return TranslationResult.Unavailable
        // Bộ nhớ dịch hay chen câu "na ná" lạc đề: chỉ nhận mục của đúng câu này.
        val raw = if (dto.matches.isNullOrEmpty()) {
            dto.responseData?.translatedText
        } else {
            dto.matches
                .filter { letters(decodeHtml(it.segment.orEmpty())) == letters(sentence) }
                .maxByOrNull { it.match.number() }
                ?.translation
        }
        val translated = Normalizer.normalize(decodeHtml(raw.orEmpty()), Normalizer.Form.NFC)
            .replace(Regex("<[^>]*>"), "").trim()
        return if (translated.none { it.isLetter() } || letters(translated) == letters(sentence)) {
            TranslationResult.NoTranslation
        } else {
            TranslationResult.Found(translated)
        }
    }

    /** Trạng thái lỗi hoặc hết hạn ngạch thì không dùng được phản hồi. */
    private fun TranslationDto.isUsable(): Boolean {
        val status = responseStatus?.let { runCatching { it.asString.trim().toInt() }.getOrNull() }
        if (status != null && status != 200) return false
        return !responseData?.translatedText.orEmpty().startsWith("MYMEMORY WARNING", ignoreCase = true)
    }

    private fun remember(key: String, result: TranslationResult) = synchronized(memo) {
        memo[key] = result
        if (memo.size > MEMO_LIMIT) memo.remove(memo.keys.first())
    }

    private fun interpret(dto: TranslationDto, key: String): TranslationResult {
        if (!dto.isUsable()) return TranslationResult.Unavailable

        // `responseData` chỉ là ứng viên đứng đầu và hay là mẩu câu lạc đề ("serendipity" -> "Quán "Tình cờ"..."):
        // chọn lại trong `matches`. Một từ nhiều nghĩa ("bank": "góc lượn" / "Ngân hàng") có nhiều mục ngang điểm
        // mà không có tín hiệu nào cho biết mục nào đúng, nên giữ vài nghĩa thay vì đoán một.
        val candidates = dto.matches.orEmpty()
            .filter { it.segment.sameWord(key) }
            .mapNotNull { m -> clean(m.translation)?.let { it to m } }
            // Chỉ so phần chữ: "} Book;", "Karaoke?" vẫn là chính từ đang tra, không phải bản dịch.
            .filter { (text, _) -> letters(text) != letters(key) }
        // MyMemory hay chấm `quality` 0 cho cả nghĩa đúng ("curious": "tò mò") nên không loại theo điểm này,
        // chỉ dùng để xếp thứ tự khi độ khớp `match` bằng nhau.
        val meanings = candidates
            .sortedWith(
                compareByDescending<Pair<String, TranslationMatchDto>> { it.second.match.number() }
                    .thenByDescending { it.second.quality.number() }
                    .thenByDescending { it.second.usageCount.number() },
            )
            // Một mục có thể chứa sẵn nhiều nghĩa ("sách; ghi chép"): tách ra rồi mới loại trùng.
            .flatMap { (text, _) -> text.split(';').mapNotNull(::clean) }
            .filter { letters(it) != letters(key) }
            .distinctBy { letters(it) }
            .take(MAX_MEANINGS)
        if (meanings.isNotEmpty()) return TranslationResult.Found(meanings.joinToString("; "))

        // Không có `matches` (định dạng cũ) thì dùng bản dịch chính nếu nó sạch.
        if (dto.matches.isNullOrEmpty()) {
            val text = clean(dto.responseData?.translatedText)
            if (text != null && letters(text) != letters(key)) return TranslationResult.Found(text)
        }
        return TranslationResult.NoTranslation
    }

    /** Giải mã HTML, bỏ thẻ; null nếu còn rác (rỗng, không có chữ, dấu hiệu lỗi của hệ thống dịch). */
    private fun clean(raw: String?): String? {
        // Bỏ dấu câu ở hai đầu: "Karaoke?" vẫn là từ gốc chứ không phải bản dịch.
        val text = Normalizer.normalize(decodeHtml(raw.orEmpty()), Normalizer.Form.NFC).replace(Regex("<[^>]*>"), "").trim().trim { it in EDGE_PUNCTUATION || it.isWhitespace() }
        if (text.none { it.isLetter() }) return null
        if (text.startsWith("[object ", ignoreCase = true)) return null
        return text
    }

    /** Đúng từ đang tra, không kèm dấu câu hay chữ khác ("Serendipity." là câu thoại phim, không phải nghĩa của từ). */
    private fun String?.sameWord(key: String) =
        this != null && Normalizer.normalize(trim(), Normalizer.Form.NFC).equals(key, ignoreCase = true)

    /** Chữ và số viết thường, dạng NFC, bỏ mọi ký tự khác: để so "Sách" với "sách" dù khác cách mã hóa dấu. */
    private fun letters(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFC).filter { it.isLetterOrDigit() }.lowercase()

    private fun JsonElement?.number(): Double =
        this?.let { runCatching { it.asString.trim().toDouble() }.getOrNull() } ?: 0.0

    private companion object {
        const val MEMO_LIMIT = 300
        /** Giới hạn độ dài `q` của MyMemory. */
        const val MAX_QUERY_BYTES = 500
        const val MAX_MEANINGS = 3
        const val EDGE_PUNCTUATION_CHARS = ".,;:!?…\"'“”‘’-–—"
        val EDGE_PUNCTUATION = EDGE_PUNCTUATION_CHARS.toSet()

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
