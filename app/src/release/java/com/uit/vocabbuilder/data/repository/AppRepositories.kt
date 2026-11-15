package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.domain.repository.DictionaryRepository

/**
 * Bản release: chưa có DictionaryRepository chính thức (#6, #7). Bản tạm chỉ nằm trong
 * `src/debug`, nên bản release dừng ngay với thông báo rõ thay vì chạy bằng code tạm.
 */
object AppRepositories {
    fun dictionary(api: DictionaryApi): DictionaryRepository =
        TODO("Chưa có DictionaryRepository chính thức (#6, #7)")
}
