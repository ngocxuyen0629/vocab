package com.uit.vocabbuilder.domain

/** Phát âm một từ. UI chỉ biết interface này, nên Preview/test dùng bản giả được. */
fun interface Speaker {
    fun speak(text: String)
}
