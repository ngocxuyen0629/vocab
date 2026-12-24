package com.uit.vocabbuilder.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Máy có đọc được tiếng Anh không. */
enum class SpeechStatus { CHECKING, READY, UNAVAILABLE }

/** Phát âm một từ. UI chỉ biết interface này, nên Preview/test dùng bản giả được. */
fun interface Speaker {
    fun speak(text: String)

    /** Cho màn phụ thuộc vào âm thanh (Nghe và gõ) biết để báo thay vì im lặng. Bản giả mặc định đọc được. */
    val status: StateFlow<SpeechStatus> get() = AlwaysReady

    /** Kiểm tra lại sau khi người dùng cài giọng đọc; kết quả báo qua [status]. */
    fun recheck() {}
}

private val AlwaysReady = MutableStateFlow(SpeechStatus.READY).asStateFlow()
