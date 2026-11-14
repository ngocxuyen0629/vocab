package com.uit.vocabbuilder.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.repository.SavedWordRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
