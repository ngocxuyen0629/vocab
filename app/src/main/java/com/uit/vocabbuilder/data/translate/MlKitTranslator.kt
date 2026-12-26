package com.uit.vocabbuilder.data.translate

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.uit.vocabbuilder.domain.Translator
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Dịch bằng ML Kit ngay trên máy: không cần API key, chữ không gửi đi đâu để dịch. Lần đầu tải gói
 * Anh - Việt (khoảng 30 MB) qua mạng, sau đó dịch được cả khi offline.
 */
class MlKitTranslator : Translator {
    private val client by lazy {
        Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.VIETNAMESE)
                .build(),
        )
    }

    override suspend fun toVietnamese(text: String): String? {
        if (!client.downloadModelIfNeeded().succeeds()) return null
        val result = client.translate(text)
        return if (result.succeeds()) result.result else null
    }

    private suspend fun Task<*>.succeeds(): Boolean = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            task.exception?.let { Log.w("MlKitTranslator", "Không dịch được", it) }
            continuation.resume(task.isSuccessful)
        }
    }
}
