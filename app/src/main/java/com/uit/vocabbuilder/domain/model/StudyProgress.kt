package com.uit.vocabbuilder.domain.model

import com.uit.vocabbuilder.domain.study.Days

/** Số từ mới lưu trong tuần bắt đầu từ [startDay] (thứ Hai, tính bằng [Days.epochDay]). */
data class NewWords(val startDay: Long, val count: Int)

/** Kết quả trắc nghiệm trong một ngày hoặc một tuần bắt đầu từ [startDay]. */
data class PeriodAccuracy(val startDay: Long, val correct: Int, val total: Int) {
    /** Từ 0 đến 1; null nếu không làm bài nào (khác với làm sai hết là 0). */
    val ratio: Float? get() = if (total == 0) null else correct.toFloat() / total
}

/** Số liệu cho các biểu đồ tiến độ. Khoảng thời gian không có dữ liệu vẫn có mặt với số 0; cũ nhất trước. */
data class StudyProgress(
    val newWordsByWeek: List<NewWords> = emptyList(),
    val accuracyByDay: List<PeriodAccuracy> = emptyList(),
    val accuracyByWeek: List<PeriodAccuracy> = emptyList(),
    /** Số từ ở từng hộp ôn, chỉ số là số hộp 0..[ReviewSchedule.MAX_BOX]. */
    val wordsByBox: List<Int> = emptyList(),
)

/** Điểm của một bài trắc nghiệm, đủ để gộp theo ngày / tuần. */
data class QuizScore(val finishedAt: Long, val correct: Int, val total: Int)

/** Gộp mốc thời gian thành từng ngày / tuần theo giờ địa phương; hàm thuần để test không cần DB. */
object ProgressBuckets {
    /** Thứ Hai của tuần chứa [day]. Ngày 0 (1/1/1970) là thứ Năm. */
    fun weekStart(day: Long): Long = day - Math.floorMod(day + 3, 7L)

    fun newWordsByWeek(createdAt: List<Long>, today: Long, weeks: Int, dayOf: (Long) -> Long): List<NewWords> {
        val counts = createdAt.groupingBy { weekStart(dayOf(it)) }.eachCount()
        return lastWeeks(today, weeks).map { NewWords(it, counts[it] ?: 0) }
    }

    fun accuracyByDay(scores: List<QuizScore>, today: Long, days: Int, dayOf: (Long) -> Long): List<PeriodAccuracy> =
        accuracy(scores, (today - days + 1..today).toList()) { dayOf(it) }

    fun accuracyByWeek(scores: List<QuizScore>, today: Long, weeks: Int, dayOf: (Long) -> Long): List<PeriodAccuracy> =
        accuracy(scores, lastWeeks(today, weeks)) { weekStart(dayOf(it)) }

    private fun lastWeeks(today: Long, weeks: Int): List<Long> =
        (weeks - 1 downTo 0).map { weekStart(today) - it * 7L }

    private fun accuracy(scores: List<QuizScore>, starts: List<Long>, startOf: (Long) -> Long): List<PeriodAccuracy> {
        val groups = scores.groupBy { startOf(it.finishedAt) }
        return starts.map { start ->
            val group = groups[start].orEmpty()
            PeriodAccuracy(start, group.sumOf { it.correct }, group.sumOf { it.total })
        }
    }
}
