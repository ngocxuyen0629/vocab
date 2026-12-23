package com.uit.vocabbuilder.domain.study

/** Chuỗi ngày liên tiếp có học (ôn thẻ hoặc làm quiz). */
interface StudyStreak {
    /** Số ngày liên tiếp tính đến hôm nay; 0 nếu hôm qua và hôm nay đều chưa học. */
    fun current(): Int

    /** Ghi nhận hôm nay đã học; gọi nhiều lần trong ngày chỉ tính một. */
    fun recordStudy()

    companion object {
        /** Không làm gì: mặc định cho ViewModel/test không quan tâm chuỗi ngày. */
        val None = object : StudyStreak {
            override fun current() = 0
            override fun recordStudy() = Unit
        }
    }
}
