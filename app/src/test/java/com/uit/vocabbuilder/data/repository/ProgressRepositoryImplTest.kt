package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.dao.BoxCountRow
import com.uit.vocabbuilder.data.local.dao.ProgressDao
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.domain.model.PeriodAccuracy
import com.uit.vocabbuilder.domain.model.ProgressBuckets
import com.uit.vocabbuilder.domain.model.StudyProgress
import com.uit.vocabbuilder.domain.study.Days
import com.uit.vocabbuilder.domain.study.Days.DAY_MS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProgressRepositoryImplTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: ProgressRepositoryImpl
    private val logger = RecordingLogger()

    /** Thứ Tư 23/12/2026; tuần bắt đầu thứ Hai 21/12. */
    private val today = 20_810L
    private val monday = 20_808L

    @Before
    fun setUp() {
        db = inMemoryDb()
        repo = repo(db.progressDao())
    }

    @After
    fun tearDown() = db.close()

    private fun repo(dao: ProgressDao) =
        ProgressRepositoryImpl(dao, FakeClock(today * DAY_MS + 1_000), logger, dayOf = { Days.epochDay(it, offsetMs = 0) })

    private suspend fun word(text: String, day: Long, box: Int = 0) =
        db.wordDao().insert(SavedWord(word = text, definition = "d", reviewBox = box, createdAt = day * DAY_MS))

    private suspend fun quiz(day: Long, correct: Int, total: Int) =
        db.quizDao().insertSession(QuizSessionEntity(startedAt = 0, finishedAt = day * DAY_MS, totalQuestions = total, correctCount = correct))

    @Test
    fun emptyDatabase_givesEveryPeriodWithZeros() = runTest {
        val p = repo.progress.first()
        assertEquals(ProgressRepositoryImpl.WEEKS, p.newWordsByWeek.size)
        assertEquals(0, p.newWordsByWeek.sumOf { it.count })
        assertEquals((today - 6..today).toList(), p.accuracyByDay.map { it.startDay })
        assertEquals(ProgressRepositoryImpl.WEEKS, p.accuracyByWeek.size)
        assertNull(p.accuracyByDay.last().ratio)
        assertEquals(List(7) { 0 }, p.wordsByBox)
    }

    @Test
    fun newWords_areCountedPerWeekFromMonday() = runTest {
        word("a", monday)
        word("b", today)
        word("c", monday - 1) // Chủ nhật tuần trước
        word("old", monday - 7 * 7 - 1) // ngay trước tuần đầu tiên của biểu đồ
        word("first", monday - 7 * 7)

        val weeks = repo.progress.first().newWordsByWeek
        assertEquals(monday, weeks.last().startDay)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 1, 2), weeks.map { it.count })
    }

    @Test
    fun accuracy_sumsSessionsPerDayAndWeek_andKeepsEmptyPeriods() = runTest {
        quiz(today, 3, 4)
        quiz(today, 1, 4)
        quiz(today - 1, 0, 5)
        quiz(monday - 1, 5, 5)

        val p = repo.progress.first()
        assertEquals(PeriodAccuracy(today, 4, 8), p.accuracyByDay[6])
        assertEquals(0.5f, p.accuracyByDay[6].ratio)
        assertEquals(0f, p.accuracyByDay[5].ratio) // làm sai hết
        assertNull(p.accuracyByDay[4].ratio) // không làm bài
        assertEquals(PeriodAccuracy(monday, 4, 13), p.accuracyByWeek[7])
        assertEquals(PeriodAccuracy(monday - 7, 5, 5), p.accuracyByWeek[6])
        assertNull(p.accuracyByWeek[0].ratio)
    }

    @Test
    fun boxes_includeOldWordsAndEmptyBoxes() = runTest {
        word("a", 1, box = 0)
        word("b", 1, box = 0)
        word("c", today, box = 6)
        assertEquals(listOf(2, 0, 0, 0, 0, 0, 1), repo.progress.first().wordsByBox)
    }

    @Test
    fun weekStart_isMondayEvenBeforeTheEpoch() {
        assertEquals(-3L, ProgressBuckets.weekStart(0)) // 1/1/1970 là thứ Năm
        assertEquals(monday, ProgressBuckets.weekStart(monday))
        assertEquals(monday, ProgressBuckets.weekStart(monday + 6))
        assertEquals(-10L, ProgressBuckets.weekStart(-4))
    }

    @Test
    fun databaseError_givesEmptyProgress() = runTest {
        val broken = object : ProgressDao by db.progressDao() {
            override fun observeBoxes(): Flow<List<BoxCountRow>> = flow { throw SQLiteException("corrupt") }
        }
        assertEquals(StudyProgress(), repo(broken).progress.first())
        assertEquals(1, logger.errors.size)
    }
}
