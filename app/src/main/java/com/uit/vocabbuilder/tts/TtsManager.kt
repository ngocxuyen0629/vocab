package com.uit.vocabbuilder.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.uit.vocabbuilder.domain.Speaker
import java.util.Locale

/**
 * Bọc Android TextToSpeech API để phát âm từ tiếng Anh.
 *
 * - Engine khởi tạo bất đồng bộ: nếu [speak] được gọi trước khi xong thì từ cuối cùng được giữ lại
 *   và phát ngay khi engine sẵn sàng (thay vì im lặng bỏ qua lần bấm đầu).
 * - Máy không có engine / không hỗ trợ tiếng Anh (Mỹ): ghi log và bỏ qua, không crash.
 */
class TtsManager(context: Context) : Speaker {
    private enum class State { INITIALIZING, READY, UNAVAILABLE, SHUTDOWN }

    // speak() chạy trên UI thread, onInit có thể chạy trên binder thread => mọi truy cập state/pending qua lock.
    private val lock = Any()
    private var state = State.INITIALIZING
    private var pending: String? = null
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        onInit(status)
    }

    private fun onInit(status: Int) {
        val toPlay: String?
        synchronized(lock) {
            if (state == State.SHUTDOWN) return
            val ok = status == TextToSpeech.SUCCESS && tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
            state = if (ok) State.READY else State.UNAVAILABLE
            if (!ok) Log.w(TAG, "TextToSpeech không dùng được (status=$status)")
            toPlay = if (ok) pending else null
            pending = null
        }
        toPlay?.let { play(it) }
    }

    override fun speak(text: String) {
        if (text.isBlank()) return
        val toPlay: String? = synchronized(lock) {
            when (state) {
                State.READY -> text
                State.INITIALIZING -> {
                    pending = text
                    null
                }
                State.UNAVAILABLE -> {
                    // Người dùng có thể đã tải giọng en-US xong: thử lại thay vì im lặng vĩnh viễn.
                    if (tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE) {
                        state = State.READY
                        text
                    } else {
                        Log.w(TAG, "Bỏ qua phát âm vì TextToSpeech không dùng được")
                        null
                    }
                }
                State.SHUTDOWN -> null
            }
        }
        toPlay?.let { play(it) }
    }

    private fun play(text: String) {
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
        if (result == TextToSpeech.ERROR) Log.w(TAG, "TextToSpeech.speak lỗi với \"$text\"")
    }

    fun shutdown() {
        synchronized(lock) {
            if (state == State.SHUTDOWN) return
            state = State.SHUTDOWN
            pending = null
        }
        tts.stop()
        tts.shutdown()
    }

    private companion object {
        const val TAG = "TtsManager"
    }
}
