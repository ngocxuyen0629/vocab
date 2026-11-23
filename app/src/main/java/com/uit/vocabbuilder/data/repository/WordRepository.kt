package com.uit.vocabbuilder.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.uit.vocabbuilder.data.local.DemoSeed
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

    /** Sổ từ tải theo trang 20 từ; ViewModel nên gọi `.cachedIn(viewModelScope)`. */
    fun savedWordsPaged(): Flow<PagingData<SavedWord>> =
        Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = 10, // còn 10 dòng nữa là tải trang kế
                enablePlaceholders = false,
            ),
            // Phải tạo PagingSource mới mỗi lần: Room vô hiệu hoá cái cũ khi bảng đổi.
            pagingSourceFactory = { dao.pagingSource() },
        ).flow

    /** Tổng số từ trong bảng (COUNT), dùng cho bộ đếm của demo. */
    val savedWordCount: Flow<Int> = dao.observeCount()

    /** Chỉ cho demo Paging: thêm 1.000 từ mẫu nếu chưa có. */
    suspend fun seedDemoWords() = DemoSeed.seed(dao)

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

    companion object {
        const val PAGE_SIZE = 20
    }
}
