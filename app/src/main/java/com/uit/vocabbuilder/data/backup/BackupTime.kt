package com.uit.vocabbuilder.data.backup

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Thời gian trong CSV viết dạng chữ (UTC, vd. 2026-12-23T10:00:00.000Z). Nếu ghi số mili giây thì Excel hiện
 * thành 1.766E+12 và lưu lại đúng như vậy, mất giá trị gốc.
 */
internal object BackupTime {
    private val PATTERN = Regex("""\d{4,}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d{3})?Z""")

    // SimpleDateFormat không an toàn đa luồng nên tạo mới; java.time cần API 26 (minSdk là 24).
    private fun format() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }

    fun write(time: Long): String = format().format(Date(time))

    /** Nhận dạng chữ như trên (có hoặc không có mili giây) và số epoch mili giây; null nếu không đọc được. */
    fun read(text: String): Long? {
        text.toLongOrNull()?.let { return it }
        if (!PATTERN.matches(text)) return null
        val full = if ('.' in text) text else text.dropLast(1) + ".000Z"
        return format().parse(full, ParsePosition(0))?.time
    }
}
