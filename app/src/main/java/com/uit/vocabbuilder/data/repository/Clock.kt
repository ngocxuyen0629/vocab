package com.uit.vocabbuilder.data.repository

import android.util.Log
import kotlinx.coroutines.CancellationException

/** Nguồn thời gian được tiêm vào repository để unit test điều khiển được giờ. */
fun interface Clock {
    fun now(): Long

    companion object {
        val SYSTEM = Clock { System.currentTimeMillis() }
    }
}

/** Nơi repository báo lỗi DB đã bị nuốt; test truyền bản ghi lại để kiểm tra. */
fun interface ErrorLogger {
    fun log(message: String, error: Throwable)

    companion object {
        val ANDROID = ErrorLogger { message, error -> Log.w("VocabRepository", message, error) }
    }
}

/** Chạy thao tác DB; lỗi thì ghi log và trả [fallback]. Không nuốt CancellationException. */
internal inline fun <T> ErrorLogger.guard(message: String, fallback: T, block: () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log(message, e)
        fallback
    }
