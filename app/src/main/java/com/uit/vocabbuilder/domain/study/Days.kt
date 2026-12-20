package com.uit.vocabbuilder.domain.study

import java.util.TimeZone

object Days {
    const val DAY_MS = 24 * 60 * 60 * 1000L

    /** Số ngày kể từ 1/1/1970 theo **giờ địa phương** của máy, để "hôm nay" đổi lúc nửa đêm của người dùng. */
    fun epochDay(now: Long, offsetMs: Long = TimeZone.getDefault().getOffset(now).toLong()): Long =
        Math.floorDiv(now + offsetMs, DAY_MS)
}
