package com.uit.vocabbuilder.ui.welcome

import android.content.Context

/** Ghi nhớ người dùng đã qua màn Chào mừng chưa (chỉ hiện ở lần mở app đầu tiên). */
class WelcomePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("welcome", Context.MODE_PRIVATE)

    val isDone: Boolean get() = prefs.getBoolean(KEY_DONE, false)

    fun markDone() = prefs.edit().putBoolean(KEY_DONE, true).apply()

    private companion object {
        const val KEY_DONE = "done"
    }
}
