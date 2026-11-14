package com.uit.vocabbuilder.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.repository.Clock
import com.uit.vocabbuilder.data.repository.ErrorLogger

fun inMemoryDb(): AppDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** Đồng hồ giả: mỗi lần gọi now() trả về giá trị hiện tại; test tự chỉnh [time]. */
class FakeClock(var time: Long = 1_000L) : Clock {
    override fun now(): Long = time
}

/** Ghi lại các lỗi repository đã nuốt. */
class RecordingLogger : ErrorLogger {
    val errors = mutableListOf<Throwable>()
    override fun log(message: String, error: Throwable) {
        errors += error
    }
}
