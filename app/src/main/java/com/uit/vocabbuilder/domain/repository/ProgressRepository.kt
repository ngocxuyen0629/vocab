package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.StudyProgress
import kotlinx.coroutines.flow.Flow

/** Số liệu tiến độ theo thời gian cho màn Thống kê (S6 #54). */
interface ProgressRepository {
    /** Tính đến thời điểm collect; tự cập nhật khi sổ từ hoặc lịch sử trắc nghiệm đổi. */
    val progress: Flow<StudyProgress>
}
