package com.uit.vocabbuilder.demo

import androidx.room.withTransaction
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.local.mapper.toEntity
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import java.util.concurrent.TimeUnit

enum class SeedResult { SEEDED, SKIPPED_NOT_EMPTY }

/** Ghi [DemoData] vào DB trong một transaction: hoặc có đủ bộ, hoặc giữ nguyên như cũ. */
class DemoSeeder(private val db: AppDatabase) {

    /** [reset] = false: DB đã có dữ liệu thì bỏ qua. [reset] = true: xóa toàn bộ dữ liệu cũ trước khi nạp. */
    suspend fun seed(now: Long, reset: Boolean = false): SeedResult = db.withTransaction {
        if (reset) {
            clear()
        } else if (!isEmpty()) {
            return@withTransaction SeedResult.SKIPPED_NOT_EMPTY
        }
        insertWords(now)
        insertHistory(now)
        insertQuizzes(now)
        SeedResult.SEEDED
    }

    // Dùng SQL trực tiếp để không phải thêm vào DAO những hàm chỉ phục vụ demo.
    private fun clear() {
        val sqlite = db.openHelper.writableDatabase
        // quiz_answers bị xóa theo quiz_sessions (CASCADE).
        TABLES.forEach { sqlite.execSQL("DELETE FROM $it") }
    }

    private fun isEmpty(): Boolean = TABLES.none { table ->
        db.openHelper.writableDatabase.query("SELECT EXISTS(SELECT 1 FROM $table)").use {
            it.moveToFirst()
            it.getInt(0) == 1
        }
    }

    private suspend fun insertWords(now: Long) {
        DemoData.words.forEachIndexed { index, word ->
            db.wordDao().insert(
                SavedWord(
                    word = word.text,
                    phonetic = word.phonetic,
                    partOfSpeech = word.partOfSpeech,
                    definition = word.definition,
                    example = word.example,
                    isFavorite = word.favorite,
                    isKnown = word.known,
                    createdAt = now - TimeUnit.HOURS.toMillis(1L + index * 6L),
                ),
            )
        }
    }

    private suspend fun insertHistory(now: Long) {
        DemoData.recentSearches.forEachIndexed { index, text ->
            db.searchHistoryDao().upsert(
                SearchHistoryEntity(word = text, searchedAt = now - TimeUnit.MINUTES.toMillis(10L * (index + 1))),
            )
        }
    }

    private suspend fun insertQuizzes(now: Long) {
        val definitions = DemoData.words.associate { it.text to it.definition }
        DemoData.quizzes.forEach { quiz ->
            // Đi qua toEntity như repository để isCorrect luôn khớp với đáp án đã chọn.
            val answers = quiz.answers.mapIndexed { position, answer ->
                QuizAnswerInput(
                    text = answer.word,
                    chosenAnswer = definitions.getValue(answer.chosenWord),
                    correctAnswer = definitions.getValue(answer.word),
                ).toEntity(position)
            }
            val finishedAt = now - TimeUnit.HOURS.toMillis(quiz.hoursAgo)
            db.quizDao().insertSessionWithAnswers(
                QuizSessionEntity(
                    startedAt = finishedAt - TimeUnit.MINUTES.toMillis(3),
                    finishedAt = finishedAt,
                    totalQuestions = answers.size,
                    correctCount = answers.count { it.isCorrect },
                ),
                answers,
            )
        }
    }

    private companion object {
        val TABLES = listOf("saved_words", "search_history", "quiz_sessions", "decks")
    }
}
