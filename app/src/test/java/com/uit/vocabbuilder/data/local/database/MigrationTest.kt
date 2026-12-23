package com.uit.vocabbuilder.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.local.entity.WordCacheEntity
import com.uit.vocabbuilder.data.repository.DeckRepositoryImpl
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import com.uit.vocabbuilder.domain.model.DeckResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Tạo file DB đúng schema v1 (bản trên main trước PR này) rồi mở bằng Room v2.
 * Room tự kiểm tra schema sau khi migrate và ném lỗi nếu SQL trong Migration không khớp Entity.
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "migration-test.db"

    @Before
    fun createVersion1() {
        context.deleteDatabase(name)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `saved_words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`word` TEXT NOT NULL, `phonetic` TEXT, `partOfSpeech` TEXT, `definition` TEXT NOT NULL, " +
                    "`example` TEXT, `audioUrl` TEXT, `createdAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_words_word` ON `saved_words` (`word`)")
            // v1 lưu nguyên văn từ API: có chữ hoa, khoảng trắng, và trùng khác hoa thường.
            listOf(
                "('Apple', 'a fruit', 100)",
                "('apple', 'a company', 200)",
                "(' English ', 'a language', 300)",
            ).forEach { values ->
                db.execSQL("INSERT INTO saved_words (word, definition, createdAt) VALUES $values")
            }
            db.version = 1
        }
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun migrate1To2_normalizesWordsAndAddsNewTables() = runTest {
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            // "Apple" và "apple" gộp thành một, giữ dòng lưu trước; mọi từ về dạng trim + lowercase.
            val words = db.wordDao().observeAll().first().sortedBy { it.createdAt }
            assertEquals(listOf("apple", "english"), words.map { it.word })
            assertEquals("a fruit", words[0].definition)
            assertFalse(words.any { it.isFavorite })
            assertFalse(words.any { it.isKnown })

            // Repository tìm được dòng cũ bằng khóa đã chuẩn hóa.
            val repo = SavedWordRepositoryImpl(db.wordDao())
            assertTrue(repo.isSaved("English").first())
            assertTrue(repo.setFavorite(" ENGLISH", true))

            db.searchHistoryDao().upsert(SearchHistoryEntity("apple", 1))
            assertEquals(1, db.searchHistoryDao().observeRecent(10).first().size)
        } finally {
            db.close()
        }
    }

    /** DB đúng schema v2 (app/schemas/.../2.json) có từ yêu thích và lịch sử, mở bằng Room v3. */
    @Test
    fun migrate2To3_addsKnownFlagAndKeepsData() = runTest {
        context.deleteDatabase(name)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            V2_SCHEMA.forEach(db::execSQL)
            db.execSQL(
                "INSERT INTO saved_words (word, definition, isFavorite, createdAt) " +
                    "VALUES ('apple', 'a fruit', 1, 100), ('cat', 'an animal', 0, 200)",
            )
            db.execSQL("INSERT INTO search_history (word, searchedAt) VALUES ('apple', 50)")
            db.execSQL(
                "INSERT INTO quiz_sessions (id, startedAt, finishedAt, totalQuestions, correctCount) VALUES (1, 10, 20, 1, 0)",
            )
            db.execSQL(
                "INSERT INTO quiz_answers (sessionId, position, word, chosenAnswer, correctAnswer, isCorrect) " +
                    "VALUES (1, 0, 'apple', 'an animal', 'a fruit', 0)",
            )
            db.version = 2
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            val words = db.wordDao().observeAll().first().associateBy { it.word }
            assertEquals(setOf("apple", "cat"), words.keys)
            assertTrue(words.getValue("apple").isFavorite)
            assertFalse(words.values.any { it.isKnown })
            assertEquals(1, db.searchHistoryDao().observeRecent(10).first().size)

            val repo = SavedWordRepositoryImpl(db.wordDao())
            assertTrue(repo.setKnown("cat", true))
            assertEquals(1, repo.counts.first().known)

            // Lịch sử quiz còn nguyên, và khóa ngoại CASCADE vẫn hoạt động sau khi nâng version.
            assertEquals("apple", db.quizDao().observeSessionWithAnswers(1).first()!!.answers.single().word)
            db.quizDao().clearAll()
            assertTrue(db.quizDao().observeWeakWords(10).first().isEmpty())
        } finally {
            db.close()
        }
    }

    /** DB đúng schema v3 (app/schemas/.../3.json) có từ đã lưu, mở bằng Room v4 thì thêm bảng đệm tra từ. */
    @Test
    fun migrate3To4_addsWordCacheAndKeepsData() = runTest {
        context.deleteDatabase(name)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            V3_SCHEMA.forEach(db::execSQL)
            db.execSQL("INSERT INTO saved_words (word, definition, isKnown, createdAt) VALUES ('apple', 'a fruit', 1, 100)")
            db.version = 3
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            val words = db.wordDao().observeAll().first()
            assertEquals(listOf("apple"), words.map { it.word })
            assertTrue(words.single().isKnown)

            assertNull(db.wordCacheDao().find("apple"))
            db.wordCacheDao().upsert(WordCacheEntity("apple", "{}", 1))
            assertEquals("{}", db.wordCacheDao().find("apple")?.json)
        } finally {
            db.close()
        }
    }

    /** DB đúng schema v4 (app/schemas/.../4.json) mở bằng Room v5: từ cũ ở hộp 0 và đến hạn ngay. */
    @Test
    fun migrate4To5_addsReviewScheduleAndKeepsData() = runTest {
        context.deleteDatabase(name)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            V4_SCHEMA.forEach(db::execSQL)
            db.execSQL("INSERT INTO saved_words (word, definition, isKnown, createdAt) VALUES ('apple', 'a fruit', 1, 100)")
            db.version = 4
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            val apple = db.wordDao().getByWord("apple")!!
            assertTrue(apple.isKnown)
            assertEquals(0, apple.reviewBox)
            assertEquals(0L, apple.dueAt)

            val repo = SavedWordRepositoryImpl(db.wordDao())
            assertEquals(listOf("apple"), repo.dueWords(10).map { it.text })
            assertTrue(repo.review("apple", remembered = true))
            assertTrue(repo.dueWords(10).isEmpty())
        } finally {
            db.close()
        }
    }

    /** DB đúng schema v5 (app/schemas/.../5.json) mở bằng Room v6: thêm bộ từ, dữ liệu cũ giữ nguyên. */
    @Test
    fun migrate5To6_addsDecksAndKeepsData() = runTest {
        context.deleteDatabase(name)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { db ->
            V5_SCHEMA.forEach(db::execSQL)
            db.execSQL(
                "INSERT INTO saved_words (word, definition, isFavorite, isKnown, reviewBox, dueAt, createdAt) " +
                    "VALUES ('apple', 'a fruit', 1, 1, 3, 500, 100)",
            )
            db.execSQL("INSERT INTO quiz_sessions (startedAt, finishedAt, totalQuestions, correctCount) VALUES (10, 20, 4, 3)")
            db.version = 5
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            val apple = db.wordDao().getByWord("apple")!!
            assertTrue(apple.isFavorite && apple.isKnown)
            assertEquals(listOf(3L, 500L, 100L), listOf(apple.reviewBox.toLong(), apple.dueAt, apple.createdAt))
            assertEquals(1, db.quizDao().observeSessions().first().size)
            assertTrue(db.deckDao().getAll().isEmpty())

            // Bộ mới dùng được, và khóa ngoại CASCADE có hiệu lực trên DB vừa nâng version.
            val decks = DeckRepositoryImpl(db.deckDao())
            val id = (decks.create("IELTS") as DeckResult.Saved).id
            assertTrue(decks.setDecks("apple", setOf(id)))
            assertEquals(1, decks.decks.first().single().wordCount)
            db.wordDao().deleteByWord("apple")
            assertEquals(0, decks.decks.first().single().wordCount)
        } finally {
            db.close()
        }
    }

    private companion object {
        /** Schema v5 = v4 với saved_words có thêm hộp và hạn ôn (thứ tự cột không ảnh hưởng). */
        val V5_SCHEMA: List<String> get() = V4_SCHEMA + listOf(
            "ALTER TABLE `saved_words` ADD COLUMN `reviewBox` INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE `saved_words` ADD COLUMN `dueAt` INTEGER NOT NULL DEFAULT 0",
        )

        /** Schema v4 = v3 + bảng đệm tra từ (app/schemas/.../4.json). */
        val V4_SCHEMA: List<String> get() = V3_SCHEMA + listOf(
            "CREATE TABLE IF NOT EXISTS `word_cache` (`word` TEXT NOT NULL, `json` TEXT NOT NULL, " +
                "`cachedAt` INTEGER NOT NULL, PRIMARY KEY(`word`))",
            "CREATE INDEX IF NOT EXISTS `index_word_cache_cachedAt` ON `word_cache` (`cachedAt`)",
        )

        /** createSql của schema v3, chép từ app/schemas/.../3.json. */
        val V3_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `saved_words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`word` TEXT NOT NULL, `phonetic` TEXT, `partOfSpeech` TEXT, `definition` TEXT NOT NULL, " +
                "`example` TEXT, `audioUrl` TEXT, `isFavorite` INTEGER NOT NULL DEFAULT 0, " +
                "`isKnown` INTEGER NOT NULL DEFAULT 0, `createdAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_words_word` ON `saved_words` (`word`)",
            "CREATE TABLE IF NOT EXISTS `search_history` (`word` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`word`))",
            "CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)",
            "CREATE TABLE IF NOT EXISTS `quiz_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, " +
                "`correctCount` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `quiz_answers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`sessionId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `word` TEXT NOT NULL, " +
                "`chosenAnswer` TEXT NOT NULL, `correctAnswer` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, " +
                "FOREIGN KEY(`sessionId`) REFERENCES `quiz_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_quiz_answers_sessionId_position` " +
                "ON `quiz_answers` (`sessionId`, `position`)",
        )
        /** createSql của schema v2, chép từ app/schemas/.../2.json. */
        val V2_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `saved_words` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`word` TEXT NOT NULL, `phonetic` TEXT, `partOfSpeech` TEXT, `definition` TEXT NOT NULL, " +
                "`example` TEXT, `audioUrl` TEXT, `isFavorite` INTEGER NOT NULL DEFAULT 0, `createdAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_words_word` ON `saved_words` (`word`)",
            "CREATE TABLE IF NOT EXISTS `search_history` (`word` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`word`))",
            "CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)",
            "CREATE TABLE IF NOT EXISTS `quiz_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, " +
                "`correctCount` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `quiz_answers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`sessionId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `word` TEXT NOT NULL, " +
                "`chosenAnswer` TEXT NOT NULL, `correctAnswer` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, " +
                "FOREIGN KEY(`sessionId`) REFERENCES `quiz_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_quiz_answers_sessionId_position` " +
                "ON `quiz_answers` (`sessionId`, `position`)",
        )
    }
}
