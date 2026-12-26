package com.uit.vocabbuilder.data.repository

import com.google.gson.stream.MalformedJsonException
import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.remote.mapper.toWordDetail
import com.uit.vocabbuilder.domain.model.LookupError
import com.uit.vocabbuilder.domain.model.LookupResult
import com.uit.vocabbuilder.domain.repository.DictionaryRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.EOFException
import java.io.IOException

/**
 * Tra từ qua Free Dictionary API. Không ném exception ra ngoài: mọi lỗi mạng/HTTP/JSON
 * được đổi thành [LookupError] để UI tự chọn câu chữ.
 */
class DictionaryRepositoryImpl(private val api: DictionaryApi) : DictionaryRepository {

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
        } catch (e: MalformedJsonException) {
            // Là IOException nhưng mạng vẫn thông: máy chủ (hoặc trang đăng nhập wifi) trả về không phải JSON.
            LookupResult.Failed(LookupError.Unknown)
        } catch (e: EOFException) {
            // JSON bị cắt giữa chừng.
            LookupResult.Failed(LookupError.Unknown)
        } catch (e: IOException) {
            // Gồm mất mạng, DNS lỗi và timeout (SocketTimeoutException).
            LookupResult.Failed(LookupError.Network)
        } catch (e: Exception) {
            // JSON sai định dạng hoặc lỗi không lường trước.
            LookupResult.Failed(LookupError.Unknown)
        }
    }
}
