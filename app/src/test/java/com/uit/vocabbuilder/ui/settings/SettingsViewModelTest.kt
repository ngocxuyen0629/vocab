package com.uit.vocabbuilder.ui.settings

import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SpeechSpeed
import com.uit.vocabbuilder.domain.settings.ThemeMode
import com.uit.vocabbuilder.ui.FakeSettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {
    private val repo = FakeSettingsRepository()
    private val scheduled = mutableListOf<AppSettings>()
    private val vm = SettingsViewModel(repo) { scheduled += it }

    @Test
    fun `voice and theme are saved without touching the reminder`() {
        vm.setAccent(Accent.UK)
        vm.setSpeed(SpeechSpeed.FAST)
        vm.setTheme(ThemeMode.DARK)
        assertEquals(AppSettings(Accent.UK, SpeechSpeed.FAST, ThemeMode.DARK), repo.settings.value)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun `turning the reminder off or changing its time reschedules`() {
        vm.setReminderEnabled(false)
        vm.setReminderEnabled(true)
        vm.setReminderTime(7, 30)
        assertEquals(listOf(false, true, true), scheduled.map { it.reminderEnabled })
        assertEquals(7 to 30, scheduled.last().let { it.reminderHour to it.reminderMinute })
    }

    @Test
    fun `picking the same time again does not reschedule`() {
        vm.setReminderTime(19, 0)
        assertTrue(scheduled.isEmpty())
    }
}
