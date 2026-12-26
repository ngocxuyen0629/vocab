package com.uit.vocabbuilder.widget

import com.uit.vocabbuilder.domain.study.Days
import com.uit.vocabbuilder.domain.study.WordOfDay
import java.util.TimeZone

/** Phần logic thuần của widget Từ của ngày (tách khỏi Android để test được). */
object WordOfDayWidget {
    /** Chờ thêm chút sau nửa đêm để chắc chắn đã sang ngày mới dù đồng hồ báo thức lệch. */
    private const val MARGIN_MS = 60_000L

    /** Từ widget phải hiện lúc [now]: cùng nguồn với thông báo nhắc học. */
    fun wordAt(now: Long): String = WordOfDay.forTime(now)

    /** Thời điểm (epoch ms) nên làm mới widget kế tiếp: ngay sau nửa đêm địa phương kế tiếp. */
    fun nextRefreshAt(now: Long, offsetMs: Long = TimeZone.getDefault().getOffset(now).toLong()): Long =
        (Days.epochDay(now, offsetMs) + 1) * Days.DAY_MS - offsetMs + MARGIN_MS
}
