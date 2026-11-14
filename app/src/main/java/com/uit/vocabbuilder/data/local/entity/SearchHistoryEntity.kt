package com.uit.vocabbuilder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Lịch sử tra: [word] (đã chuẩn hóa) là khóa chính nên mỗi từ chỉ có một dòng. */
@Entity(tableName = "search_history", indices = [Index(value = ["searchedAt"])])
data class SearchHistoryEntity(
    @PrimaryKey val word: String,
    val searchedAt: Long,
)
