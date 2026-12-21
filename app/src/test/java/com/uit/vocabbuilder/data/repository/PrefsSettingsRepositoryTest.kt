package com.uit.vocabbuilder.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SpeechSpeed
import com.uit.vocabbuilder.domain.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrefsSettingsRepositoryTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("settings_test", Context.MODE_PRIVATE)

    @Test
    fun emptyPrefs_givesDefaults() {
        assertEquals(AppSettings(), PrefsSettingsRepository(prefs).settings.value)
    }

    @Test
    fun updateIsEmittedAndSurvivesRestart() {
        val changed = AppSettings(Accent.UK, SpeechSpeed.SLOW, ThemeMode.DARK, false, 7, 30)
        val repo = PrefsSettingsRepository(prefs)
        repo.update { changed }
        assertEquals(changed, repo.settings.value)
        assertEquals(changed, PrefsSettingsRepository(prefs).settings.value)
    }

    @Test
    fun invalidStoredValues_fallBackToDefaults() {
        prefs.edit().putString("accent", "AU").putString("theme", "").putInt("reminder_hour", 99)
            .putInt("reminder_minute", -1).commit()
        assertEquals(AppSettings(), PrefsSettingsRepository(prefs).settings.value)
    }
}
