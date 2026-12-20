package com.uit.vocabbuilder.data.repository

import android.content.SharedPreferences
import com.uit.vocabbuilder.domain.study.Days
import com.uit.vocabbuilder.domain.study.StudyStreak

class PrefsStudyStreak(
    private val prefs: SharedPreferences,
    private val clock: Clock = Clock.SYSTEM,
    private val dayOf: (Long) -> Long = Days::epochDay,
) : StudyStreak {

    override fun current(): Int {
        val today = dayOf(clock.now())
        val last = prefs.getLong(KEY_LAST_DAY, NONE)
        return if (last == today || last == today - 1) prefs.getInt(KEY_COUNT, 0) else 0
    }

    override fun recordStudy() {
        val today = dayOf(clock.now())
        val last = prefs.getLong(KEY_LAST_DAY, NONE)
        if (last == today) return
        val count = if (last == today - 1) prefs.getInt(KEY_COUNT, 0) + 1 else 1
        prefs.edit().putLong(KEY_LAST_DAY, today).putInt(KEY_COUNT, count).apply()
    }

    private companion object {
        const val KEY_LAST_DAY = "last_day"
        const val KEY_COUNT = "count"
        const val NONE = Long.MIN_VALUE
    }
}
