package com.uit.vocabbuilder.ui.welcome

import android.content.Context
import com.uit.vocabbuilder.domain.repository.SavedWordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Ghi nhớ người dùng đã qua màn Chào mừng chưa (chỉ hiện ở lần mở app đầu tiên). */
class WelcomePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("welcome", Context.MODE_PRIVATE)

    /**
     * Có cần hiện màn Chào mừng không. Người đã có từ trong sổ (vd. vừa cập nhật từ bản cũ chưa có
     * màn này) coi như đã qua. Đọc prefs / DB ngoài main thread.
     */
    suspend fun shouldShow(saved: SavedWordRepository): Boolean = withContext(Dispatchers.IO) {
        when {
            prefs.getBoolean(KEY_DONE, false) -> false
            saved.counts.first().total > 0 -> {
                markDone()
                false
            }
            else -> true
        }
    }

    fun markDone() = prefs.edit().putBoolean(KEY_DONE, true).apply()

    private companion object {
        const val KEY_DONE = "done"
    }
}
