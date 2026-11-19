package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.domain.repository.DictionaryRepository

/**
 * Bản release: chưa có DictionaryRepository chính thức (#6, #7). Bản tạm chỉ nằm trong
 * `src/debug`, nên bản release dừng với thông báo rõ khi mở màn tra từ (VocabApp tạo lazy),
 * thay vì chạy bằng code tạm; các tab khác vẫn dùng được.
 */
object AppRepositories {
    fun dictionary(api: DictionaryApi): DictionaryRepository =
        TODO("Chưa có DictionaryRepository chính thức (#6, #7)")
}
