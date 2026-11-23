package com.uit.vocabbuilder.data.local

import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.entity.SavedWord

/**
 * Dữ liệu mẫu cho demo Paging 3 (chỉ có trên nhánh demo/paging-seminar).
 * Sổ từ thật chỉ vài chục từ, không đủ để thấy tải theo trang.
 */
object DemoSeed {
    const val COUNT = 1_000

    /** Chèn [count] từ giả "word1".."wordN"; gọi lại nhiều lần cũng chỉ có một bộ. */
    suspend fun seed(dao: WordDao, count: Int = COUNT, now: Long = System.currentTimeMillis()) {
        if (dao.exists("word1")) return
        val words = (1..count).map { i ->
            SavedWord(
                word = "word$i",
                definition = "Định nghĩa mẫu số $i",
                createdAt = now - i * 1_000L, // word1 mới nhất, đứng đầu danh sách
            )
        }
        dao.insertAll(words)
    }
}
