package com.uit.vocabbuilder.domain.model

/**
 * Lịch ôn tập kiểu Leitner. Mỗi từ ở một "hộp" 0..[MAX_BOX]: nhớ thì lên hộp kế và lần ôn sau cách
 * xa hơn (1, 2, 4, 8, 16, 32 ngày); quên thì về hộp 0 và ôn lại sau [RETRY_DELAY_MS].
 * Từ mới lưu có hộp 0 và đến hạn ngay.
 */
object ReviewSchedule {
    const val MAX_BOX = 6
    const val RETRY_DELAY_MS = 10 * 60 * 1000L
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private val INTERVAL_DAYS = longArrayOf(1, 2, 4, 8, 16, 32)

    /** Hộp mới và thời điểm (epoch ms) từ đến hạn ôn lại. */
    data class Step(val box: Int, val dueAt: Long)

    fun next(box: Int, remembered: Boolean, now: Long): Step {
        if (!remembered) return Step(box = 0, dueAt = now + RETRY_DELAY_MS)
        val newBox = (box.coerceIn(0, MAX_BOX) + 1).coerceAtMost(MAX_BOX)
        return Step(newBox, now + INTERVAL_DAYS[newBox - 1] * DAY_MS)
    }
}
