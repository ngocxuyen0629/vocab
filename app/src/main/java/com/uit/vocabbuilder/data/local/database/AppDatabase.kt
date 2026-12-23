package com.uit.vocabbuilder.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.uit.vocabbuilder.data.local.dao.BackupDao
import com.uit.vocabbuilder.data.local.dao.DeckDao
import com.uit.vocabbuilder.data.local.dao.ProgressDao
import com.uit.vocabbuilder.data.local.dao.QuizDao
import com.uit.vocabbuilder.data.local.dao.SearchHistoryDao
import com.uit.vocabbuilder.data.local.dao.WordCacheDao
import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.entity.DeckWordEntity
import com.uit.vocabbuilder.data.local.entity.QuizAnswerEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.data.local.entity.WordCacheEntity

/**
 * Mỗi lần đổi schema: tăng [version], viết Migration thêm vào [Migrations.ALL]
 * và commit file JSON mới trong app/schemas (Room tự sinh khi build).
 * Không dùng fallbackToDestructiveMigration để không bao giờ xóa dữ liệu người dùng.
 */
@Database(
    entities = [
        SavedWord::class,
        SearchHistoryEntity::class,
        QuizSessionEntity::class,
        QuizAnswerEntity::class,
        WordCacheEntity::class,
        DeckEntity::class,
        DeckWordEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun quizDao(): QuizDao
    abstract fun wordCacheDao(): WordCacheDao
    abstract fun deckDao(): DeckDao
    abstract fun backupDao(): BackupDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val NAME = "vocab.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(*Migrations.ALL)
                .build()
    }
}
