package com.uit.vocabbuilder.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            db.execSQL(
                "INSERT INTO saved_words (word, phonetic, partOfSpeech, definition, example, audioUrl, createdAt) " +
                    "VALUES ('apple', '/ap/', 'noun', 'a fruit', NULL, NULL, 123)",
            )
            db.version = 1
        }
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun migrate1To2_keepsSavedWordsAndAddsNewTables() = runTest {
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            val word = db.wordDao().observeAll().first().single()
            assertEquals("apple", word.word)
            assertEquals(123L, word.createdAt)
            assertFalse(word.isFavorite)

            db.searchHistoryDao().upsert(SearchHistoryEntity("apple", 1))
            assertEquals(1, db.searchHistoryDao().observeRecent(10).first().size)
        } finally {
            db.close()
        }
    }
}
