package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.SearchRecord
import kotlinx.coroutines.flow.Flow

interface SearchHistoryRepository {
    fun recent(limit: Int = 50): Flow<List<SearchRecord>>

    /** Nhận WordDetail.text; tra lại thì đưa lên đầu. */
    suspend fun record(text: String)
    suspend fun delete(text: String)
    suspend fun clear()
}
