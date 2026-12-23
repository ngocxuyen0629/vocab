package com.uit.vocabbuilder.domain.settings

import kotlinx.coroutines.flow.StateFlow

enum class Accent { US, UK }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Tốc độ đọc; [rate] là hệ số cho TextToSpeech (1.0 = tốc độ gốc của máy). */
enum class SpeechSpeed(val rate: Float) { SLOW(0.6f), NORMAL(1f), FAST(1.3f) }

/** Tùy chọn của người dùng ở màn Cài đặt; giá trị mặc định giữ đúng cách app chạy trước khi có màn này. */
data class AppSettings(
    val accent: Accent = Accent.US,
    val speed: SpeechSpeed = SpeechSpeed.NORMAL,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = true,
    /** Giờ nhắc học theo giờ địa phương. */
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
)

interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    fun update(transform: (AppSettings) -> AppSettings)
}
