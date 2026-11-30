package com.uit.vocabbuilder.data.local.dao

/** Kết quả của [WordDao.observeCounts]; không phải bảng. */
data class WordCountsRow(val total: Int, val known: Int, val favorite: Int)
