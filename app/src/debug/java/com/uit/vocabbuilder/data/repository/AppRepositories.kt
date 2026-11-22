package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.remote.api.DictionaryApi
import com.uit.vocabbuilder.data.repository.interim.InterimDictionaryRepository
import com.uit.vocabbuilder.domain.repository.DictionaryRepository

/**
 * Bản debug: dùng repository TẠM (fake implementation theo docs/architecture.md mục 4.4)
 * cho tới khi có bản chính thức của TV1 (#6, #7). Khi đó chuyển file này
 * về `main` với bản chính thức, xóa thư mục `interim` và bản ở `src/release`.
 */
object AppRepositories {
    fun dictionary(api: DictionaryApi): DictionaryRepository = InterimDictionaryRepository(api)
}
