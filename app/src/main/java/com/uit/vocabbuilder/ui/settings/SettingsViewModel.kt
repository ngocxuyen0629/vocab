package com.uit.vocabbuilder.ui.settings

import androidx.lifecycle.ViewModel
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SettingsRepository
import com.uit.vocabbuilder.domain.settings.SpeechSpeed
import com.uit.vocabbuilder.domain.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Mỗi thay đổi được lưu ngay. [onReminderChanged] đặt lại lịch nhắc, chỉ gọi khi phần nhắc học thật sự đổi. */
class SettingsViewModel(
    private val repo: SettingsRepository,
    private val onReminderChanged: (AppSettings) -> Unit,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings

    fun setAccent(accent: Accent) = repo.update { it.copy(accent = accent) }

    fun setSpeed(speed: SpeechSpeed) = repo.update { it.copy(speed = speed) }

    fun setTheme(theme: ThemeMode) = repo.update { it.copy(theme = theme) }

    fun setReminderEnabled(enabled: Boolean) = updateReminder { it.copy(reminderEnabled = enabled) }

    fun setReminderTime(hour: Int, minute: Int) =
        updateReminder { it.copy(reminderHour = hour, reminderMinute = minute) }

    private fun updateReminder(transform: (AppSettings) -> AppSettings) {
        val before = settings.value
        repo.update(transform)
        if (settings.value != before) onReminderChanged(settings.value)
    }
}
