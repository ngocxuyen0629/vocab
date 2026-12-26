package com.uit.vocabbuilder.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.SpeechStatus
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bọc Android TextToSpeech API để phát âm từ tiếng Anh.
 *
 * - Engine khởi tạo bất đồng bộ: nếu [speak] được gọi trước khi xong thì từ cuối cùng được giữ lại
 *   và phát ngay khi engine sẵn sàng (thay vì im lặng bỏ qua lần bấm đầu).
 * - Máy không có engine / không hỗ trợ tiếng Anh: ghi log và bỏ qua, không crash; [status] báo cho UI biết.
 * - Giọng và tốc độ lấy từ [settings] ở mỗi lần đọc; máy thiếu giọng Anh-Anh thì đọc giọng Anh-Mỹ.
 */
class TtsManager(
    private val context: Context,
    private val settings: () -> AppSettings = { AppSettings() },
) : Speaker {
    private enum class State { INITIALIZING, READY, UNAVAILABLE, SHUTDOWN }

    // speak() chạy trên UI thread, onInit có thể chạy trên binder thread => mọi truy cập state/pending qua lock.
    private val lock = Any()
    private val _status = MutableStateFlow(SpeechStatus.CHECKING)
    override val status: StateFlow<SpeechStatus> = _status.asStateFlow()

    /** Engine khởi tạo lỗi (máy chưa có engine): phải tạo lại mới dùng được, đặt lại giọng là không đủ. */
    private var initFailed = false
    private var state = State.INITIALIZING
        set(value) {
            field = value
            _status.value = when (value) {
                State.INITIALIZING -> SpeechStatus.CHECKING
                State.READY -> SpeechStatus.READY
                State.UNAVAILABLE, State.SHUTDOWN -> SpeechStatus.UNAVAILABLE
            }
        }
    private var pending: String? = null

    /** Giọng đang dùng, chỉ khi đúng giọng đã chọn; null là đang đọc bằng giọng thay thế hoặc chưa đặt được. */
    private var accent: Accent? = null
    /** Có trường hợp máy báo hỗ trợ tiếng Anh nhưng chưa tải giọng: chỉ biết khi đọc bị lỗi. */
    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit
        override fun onDone(utteranceId: String?) = Unit

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) = onSpeakFailed()
        override fun onError(utteranceId: String?, errorCode: Int) = onSpeakFailed()
    }

    private var tts: TextToSpeech = createEngine()

    private fun createEngine() = TextToSpeech(context.applicationContext) { status -> onInit(status) }

    private fun onInit(status: Int) {
        val toPlay: String?
        synchronized(lock) {
            if (state == State.SHUTDOWN) return
            val ok = status == TextToSpeech.SUCCESS && applyAccent()
            state = if (ok) State.READY else State.UNAVAILABLE
            initFailed = status != TextToSpeech.SUCCESS
            if (status == TextToSpeech.SUCCESS) tts.setOnUtteranceProgressListener(progressListener)
            if (!ok) Log.w(TAG, "TextToSpeech không dùng được (status=$status)")
            toPlay = if (ok) pending else null
            pending = null
        }
        toPlay?.let { play(it) }
    }

    private fun onSpeakFailed() = synchronized(lock) {
        Log.w(TAG, "TextToSpeech đọc lỗi")
        if (state == State.READY) state = State.UNAVAILABLE
    }

    override fun recheck() = synchronized(lock) {
        if (state != State.UNAVAILABLE) return
        if (initFailed) {
            state = State.INITIALIZING
            tts.shutdown()
            tts = createEngine()
        } else if (applyAccent()) {
            state = State.READY
        }
    }

    override fun speak(text: String) {
        if (text.isBlank()) return
        val toPlay: String? = synchronized(lock) {
            when (state) {
                State.READY -> {
                    if (accent != settings().accent) applyAccent()
                    text
                }
                State.INITIALIZING -> {
                    pending = text
                    null
                }
                State.UNAVAILABLE -> {
                    // Người dùng có thể đã tải giọng tiếng Anh xong: thử lại thay vì im lặng vĩnh viễn.
                    if (applyAccent()) {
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

    /** Đặt giọng theo cài đặt, thiếu thì dùng giọng Mỹ. false nếu máy không đọc được tiếng Anh. Gọi trong [lock]. */
    private fun applyAccent(): Boolean {
        val wanted = settings().accent
        val result = tts.setLanguage(wanted.locale)
        // LANG_AVAILABLE là chỉ có tiếng Anh nói chung, chưa có đúng giọng vùng. Khi đó (và khi dùng tạm giọng Mỹ)
        // để accent là null, nên lần đọc sau thử lại: cài thêm giọng là dùng được ngay, không cần mở lại app.
        accent = if (result >= TextToSpeech.LANG_COUNTRY_AVAILABLE) wanted else null
        return result >= TextToSpeech.LANG_AVAILABLE ||
            (wanted != Accent.US && tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE)
    }

    private fun play(text: String) {
        tts.setSpeechRate(settings().speed.rate)
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
        if (result == TextToSpeech.ERROR) onSpeakFailed()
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

        val Accent.locale: Locale
            get() = when (this) {
                Accent.US -> Locale.US
                Accent.UK -> Locale.UK
            }
    }
}
