package com.uit.vocabbuilder.data.repository

import android.content.SharedPreferences
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lưu [AppSettings] bằng SharedPreferences. Giá trị lạ (vd. enum đã đổi tên, giờ ngoài khoảng) thì dùng
 * mặc định thay vì làm app hỏng.
 */
class PrefsSettingsRepository(private val prefs: SharedPreferences) : SettingsRepository {
    private val _settings = MutableStateFlow(read())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    @Synchronized
    override fun update(transform: (AppSettings) -> AppSettings) {
        val new = transform(_settings.value)
        prefs.edit()
            .putString(KEY_ACCENT, new.accent.name)
            .putString(KEY_SPEED, new.speed.name)
            .putString(KEY_THEME, new.theme.name)
            .putBoolean(KEY_REMINDER, new.reminderEnabled)
            .putInt(KEY_HOUR, new.reminderHour)
            .putInt(KEY_MINUTE, new.reminderMinute)
            .apply()
        _settings.value = new
    }

    private fun read(): AppSettings {
        val default = AppSettings()
        return AppSettings(
            accent = enum(KEY_ACCENT, default.accent),
            speed = enum(KEY_SPEED, default.speed),
            theme = enum(KEY_THEME, default.theme),
            reminderEnabled = prefs.getBoolean(KEY_REMINDER, default.reminderEnabled),
            reminderHour = prefs.getInt(KEY_HOUR, default.reminderHour).takeIf { it in 0..23 } ?: default.reminderHour,
            reminderMinute = prefs.getInt(KEY_MINUTE, default.reminderMinute).takeIf { it in 0..59 } ?: default.reminderMinute,
        )
    }

    private inline fun <reified T : Enum<T>> enum(key: String, default: T): T =
        prefs.getString(key, null)?.let { name -> enumValues<T>().find { it.name == name } } ?: default

    private companion object {
        const val KEY_ACCENT = "accent"
        const val KEY_SPEED = "speed"
        const val KEY_THEME = "theme"
        const val KEY_REMINDER = "reminder_enabled"
        const val KEY_HOUR = "reminder_hour"
        const val KEY_MINUTE = "reminder_minute"
    }
}
