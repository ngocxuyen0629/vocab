package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.dto.DictionaryEntryDto
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

class WordRepository(
    private val api: DictionaryApi,
    private val dao: WordDao,
) {
    val savedWords: Flow<List<SavedWord>> = dao.observeAll()

    suspend fun lookup(word: String): Result<DictionaryEntryDto> = try {
        val entry = api.lookup(word.trim().lowercase()).first()
        Result.success(entry)
    } catch (e: HttpException) {
        Result.failure(Exception(if (e.code() == 404) "Không tìm thấy từ này" else "Lỗi máy chủ (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Lỗi kết nối mạng"))
    } catch (e: NoSuchElementException) {
        Result.failure(Exception("Không tìm thấy từ này"))
    }

    // Bản cũ, chỉ còn tới khi UI chuyển sang SavedWordRepository. Dùng chung bảng nên phải
    // chuẩn hóa khóa giống SavedWordRepositoryImpl, không thì tạo dòng mà repository mới không tìm thấy.
    suspend fun isSaved(word: String) = dao.exists(normalizeWord(word))
    suspend fun save(word: SavedWord) = dao.insert(word.copy(word = normalizeWord(word.word)))
    suspend fun delete(word: SavedWord) = dao.delete(word)
}
