package com.uit.vocabbuilder.tts

import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.domain.SpeechStatus
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowTextToSpeech

@RunWith(RobolectricTestRunner::class)
class TtsManagerTest {
    private var settings = AppSettings()
    private lateinit var manager: TtsManager
    private lateinit var shadow: ShadowTextToSpeech

    @Before
    fun setUp() {
        ShadowTextToSpeech.reset()
        manager = TtsManager(ApplicationProvider.getApplicationContext()) { settings }
        shadow = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        shadow.clearLastSpokenText()
    }

    @After
    fun tearDown() = ShadowTextToSpeech.reset()

    private fun init(status: Int) {
        if (status == TextToSpeech.SUCCESS) ShadowTextToSpeech.addLanguageAvailability(Locale.US)
        shadow.onInitListener.onInit(status)
    }

    @Test
    fun pendingWordIsPlayedWhenInitSucceeds() {
        manager.speak("hello")
        assertNull(shadow.lastSpokenText)
        init(TextToSpeech.SUCCESS)
        assertEquals("hello", shadow.lastSpokenText)
    }

    @Test
    fun onlyLastPendingWordIsPlayed() {
        manager.speak("first")
        manager.speak("second")
        init(TextToSpeech.SUCCESS)
        assertEquals("second", shadow.lastSpokenText)
    }

    @Test
    fun pendingWordIsDroppedWhenInitFails() {
        manager.speak("hello")
        init(TextToSpeech.ERROR)
        assertNull(shadow.lastSpokenText)
    }

    @Test
    fun speakPlaysImmediatelyWhenReady() {
        init(TextToSpeech.SUCCESS)
        manager.speak("world")
        assertEquals("world", shadow.lastSpokenText)
    }

    @Test
    fun changedAccentIsUsedForTheNextWord() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.UK)
        init(TextToSpeech.SUCCESS)
        assertEquals(Locale.US, shadow.currentLanguage)
        settings = AppSettings(accent = Accent.UK)
        manager.speak("colour")
        assertEquals(Locale.UK, shadow.currentLanguage)
    }

    @Test
    fun missingBritishVoice_stillSpeaks() {
        settings = AppSettings(accent = Accent.UK)
        init(TextToSpeech.SUCCESS)
        manager.speak("colour")
        assertEquals("colour", shadow.lastSpokenText)
    }

    @Test
    fun blankTextIsIgnored() {
        init(TextToSpeech.SUCCESS)
        manager.speak("   ")
        assertNull(shadow.lastSpokenText)
    }

    @Test
    fun pendingWordIsNotPlayedAfterShutdown() {
        manager.speak("hello")
        manager.shutdown()
        init(TextToSpeech.SUCCESS)
        assertNull(shadow.lastSpokenText)
    }

    @Test
    fun speakAfterShutdownIsIgnored() {
        init(TextToSpeech.SUCCESS)
        manager.shutdown()
        manager.speak("hello")
        assertNull(shadow.lastSpokenText)
    }

    @Test
    fun statusFollowsTheEngine() {
        assertEquals(SpeechStatus.CHECKING, manager.status.value)
        init(TextToSpeech.SUCCESS)
        assertEquals(SpeechStatus.READY, manager.status.value)
    }

    @Test
    fun missingEnglishVoice_isUnavailableUntilRecheckFindsIt() {
        shadow.onInitListener.onInit(TextToSpeech.SUCCESS)
        assertEquals(SpeechStatus.UNAVAILABLE, manager.status.value)
        manager.recheck()
        assertEquals(SpeechStatus.UNAVAILABLE, manager.status.value)

        ShadowTextToSpeech.addLanguageAvailability(Locale.US)
        manager.recheck()
        assertEquals(SpeechStatus.READY, manager.status.value)
    }

    @Test
    fun recheckCreatesANewEngineWhenInitFailed() {
        init(TextToSpeech.ERROR)
        assertEquals(SpeechStatus.UNAVAILABLE, manager.status.value)
        manager.recheck()
        assertEquals(SpeechStatus.CHECKING, manager.status.value)

        shadow = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        init(TextToSpeech.SUCCESS)
        assertEquals(SpeechStatus.READY, manager.status.value)
        manager.speak("hello")
        assertEquals("hello", shadow.lastSpokenText)
    }

    @Test
    fun failedUtteranceMakesSpeechUnavailable() {
        init(TextToSpeech.SUCCESS)
        shadow.utteranceProgressListener.onError("hello", TextToSpeech.ERROR_NOT_INSTALLED_YET)
        assertEquals(SpeechStatus.UNAVAILABLE, manager.status.value)
    }

    @Test
    fun recoversFromUnavailableWhenLanguageBecomesAvailable() {
        init(TextToSpeech.ERROR)
        ShadowTextToSpeech.addLanguageAvailability(Locale.US)
        manager.speak("hello")
        assertEquals("hello", shadow.lastSpokenText)
    }
}
