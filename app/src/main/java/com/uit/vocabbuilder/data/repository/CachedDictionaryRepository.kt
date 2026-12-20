package com.uit.vocabbuilder.data.repository

import com.google.gson.Gson
import com.uit.vocabbuilder.data.local.dao.WordCacheDao
import com.uit.vocabbuilder.data.local.entity.WordCacheEntity
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository

/**
 * Bọc một [DictionaryRepository] bằng bộ nhớ đệm trong Room: tra được thì ghi lại, còn mất mạng
 * hoặc máy chủ lỗi thì trả bản đã tra trước đó. "Không tìm thấy" không lấy từ đệm vì API đã xác nhận
 * từ đó không có. Lỗi đọc/ghi đệm chỉ ghi log, không làm hỏng việc tra từ.
 */
class CachedDictionaryRepository(
    private val remote: DictionaryRepository,
    private val dao: WordCacheDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
    private val maxEntries: Int = MAX_ENTRIES,
    private val gson: Gson = Gson(),
) : DictionaryRepository {

    override suspend fun lookup(word: String): LookupResult {
        val key = normalizeWord(word)
        val result = remote.lookup(word)
        if (key.isEmpty()) return result
        return when {
            result is LookupResult.Found -> {
                store(key, result.detail)
                result
            }
            result is LookupResult.Failed && result.error != LookupError.NotFound ->
                cached(key)?.let { LookupResult.Found(it) } ?: result
            else -> result
        }
    }

    private suspend fun store(key: String, detail: WordDetail) {
        logger.guard("cache lookup failed", Unit) {
            dao.put(WordCacheEntity(key, gson.toJson(detail), clock.now()), keep = maxEntries)
        }
    }

    private suspend fun cached(key: String): WordDetail? =
        logger.guard("read lookup cache failed", null) {
            dao.find(key)?.let { gson.fromJson(it.json, WordDetail::class.java) }
        }

    companion object {
        const val MAX_ENTRIES = 200
    }
}
