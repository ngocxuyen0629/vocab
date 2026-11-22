package com.uit.vocabbuilder.data.repository.interim

import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Bản cài đặt TẠM của [DictionaryRepository] để màn Tra từ / Chi tiết chạy được (#9).
 * Module API (TV1, #6/#7) thay bằng bản chính thức trong `data/remote` rồi xóa file này.
 */
class InterimDictionaryRepository(private val api: DictionaryApi) : DictionaryRepository {

    override suspend fun lookup(word: String): LookupResult {
        val key = word.trim().lowercase()
        if (key.isEmpty()) return LookupResult.Failed(LookupError.NotFound)
        return try {
            val detail = api.lookup(key).toWordDetail()
            if (detail == null) LookupResult.Failed(LookupError.NotFound) else LookupResult.Found(detail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            LookupResult.Failed(if (e.code() == 404) LookupError.NotFound else LookupError.Server(e.code()))
        } catch (e: IOException) {
            LookupResult.Failed(LookupError.Network)
        } catch (e: Exception) {
            LookupResult.Failed(LookupError.Unknown)
        }
    }
}

/** API trả nhiều entry cho cùng một từ; gộp nghĩa của tất cả entry, bỏ định nghĩa rỗng. */
internal fun List<DictionaryEntryDto>.toWordDetail(): WordDetail? {
    val first = firstOrNull() ?: return null
    val phonetic = firstNotNullOfOrNull { e ->
        e.phonetic?.takeIf { it.isNotBlank() }
            ?: e.phonetics?.firstNotNullOfOrNull { p -> p.text?.takeIf { it.isNotBlank() } }
    }
    val meanings = flatMap { it.meanings.orEmpty() }.mapNotNull { m ->
        val defs = m.definitions.orEmpty().mapNotNull { d ->
            d.definition?.takeIf { it.isNotBlank() }
                ?.let { Definition(text = it, example = d.example?.takeIf { ex -> ex.isNotBlank() }) }
        }
        if (defs.isEmpty()) null else Meaning(m.partOfSpeech?.takeIf { it.isNotBlank() }, defs)
    }
    return WordDetail(text = first.word, phonetic = phonetic, meanings = meanings)
}
