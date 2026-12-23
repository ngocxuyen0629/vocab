package com.uit.vocabbuilder.domain.backup

import java.io.InputStream
import java.io.OutputStream

enum class BackupFormat(val extension: String, val mimeType: String) {
    /** Đầy đủ nhất: giữ cả bộ chưa có từ nào. */
    JSON("json", "application/json"),

    /** Mở được bằng Excel / Google Sheets. */
    CSV("csv", "text/csv"),
}

/** Làm gì khi từ trong file đã có trong sổ. */
enum class DuplicatePolicy {
    /** Giữ nguyên bản trong sổ. */
    SKIP,

    /** Thay nghĩa, trạng thái học và lịch ôn bằng bản trong file, mục nào file không có thì giữ nguyên; bộ của từ được gộp thêm, không bị gỡ. */
    REPLACE,
}

sealed interface ExportResult {
    data class Done(val words: Int) : ExportResult
    data object Failed : ExportResult
}

sealed interface ImportResult {
    data class Done(val added: Int, val replaced: Int, val skipped: Int) : ImportResult

    /** File không dùng được; sổ từ giữ nguyên. */
    data class Invalid(val error: BackupError) : ImportResult

    /** Không mở được file hoặc lỗi DB; sổ từ giữ nguyên. */
    data object Failed : ImportResult
}

sealed interface BackupError {
    /** Không phải file sao lưu: sai định dạng, rỗng, thiếu cột bắt buộc, không phải UTF-8. */
    data object NotABackup : BackupError

    /** Do bản app mới hơn tạo ra. */
    data object NewerVersion : BackupError
    data object TooLarge : BackupError

    /** Mục thứ [position] (từ 1, không tính dòng tiêu đề của CSV) thiếu từ / nghĩa hoặc có giá trị sai. */
    data class BadWord(val position: Int) : BackupError
}

/** Xuất và nhập sổ từ (S6 #52). Không gồm lịch sử tra, lịch sử trắc nghiệm và cài đặt. */
interface BackupRepository {
    /** [open] chỉ được gọi khi đã có đủ dữ liệu để ghi, nên lỗi DB không làm hỏng file cũ. Luồng được đóng ở đây. */
    suspend fun export(format: BackupFormat, open: () -> OutputStream?): ExportResult

    /** Tự nhận biết JSON / CSV theo nội dung. Hoặc nhập được cả file, hoặc không đổi gì. */
    suspend fun import(policy: DuplicatePolicy, open: () -> InputStream?): ImportResult
}
