package com.uit.vocabbuilder.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import com.uit.vocabbuilder.domain.Speaker
import java.util.Locale

/** Bọc Android TextToSpeech API để phát âm từ tiếng Anh. */
class TtsManager(context: Context) : Speaker {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        }
    }

    override fun speak(text: String) {
        if (ready) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
