package com.uit.vocabbuilder.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Các bước nâng schema. SQL khớp với app/schemas/.../<version>.json do Room sinh. */
object Migrations {

    /**
     * v1 -> v2: chuẩn hóa từ đã lưu, thêm cờ yêu thích, bảng lịch sử tra và hai bảng quiz.
     *
     * v1 lưu `word` nguyên văn từ API và unique phân biệt hoa thường, nên có thể có cả
     * "Apple" lẫn "apple". Giữ dòng lưu sớm nhất (id nhỏ nhất) của mỗi từ rồi đổi về dạng
     * trim + lowercase, khớp với normalizeWord. lower() của SQLite chỉ đổi chữ ASCII:
     * đủ cho từ tiếng Anh, khác String.lowercase() với chữ có dấu.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "DELETE FROM `saved_words` WHERE `id` NOT IN " +
                    "(SELECT MIN(`id`) FROM `saved_words` GROUP BY lower(trim(`word`)))",
            )
            db.execSQL("UPDATE `saved_words` SET `word` = lower(trim(`word`))")

            db.execSQL("ALTER TABLE `saved_words` ADD COLUMN `isFavorite` INTEGER NOT NULL DEFAULT 0")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`word` TEXT NOT NULL, " +
                    "`searchedAt` INTEGER NOT NULL, PRIMARY KEY(`word`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_search_history_searchedAt` ON `search_history` (`searchedAt`)",
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quiz_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, " +
                    "`totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL)",
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quiz_answers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`sessionId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `word` TEXT NOT NULL, " +
                    "`chosenAnswer` TEXT NOT NULL, `correctAnswer` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`sessionId`) REFERENCES `quiz_sessions`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_quiz_answers_sessionId_position` " +
                    "ON `quiz_answers` (`sessionId`, `position`)",
            )
        }
    }

    /** v2 -> v3: thêm trạng thái học "đã biết" / "chưa nhớ"; từ cũ đều là "chưa nhớ". */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `saved_words` ADD COLUMN `isKnown` INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** v3 -> v4: thêm bảng đệm kết quả tra từ để xem lại khi mất mạng. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `word_cache` (`word` TEXT NOT NULL, `json` TEXT NOT NULL, " +
                    "`cachedAt` INTEGER NOT NULL, PRIMARY KEY(`word`))",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_word_cache_cachedAt` ON `word_cache` (`cachedAt`)")
        }
    }

    /** v4 -> v5: thêm hộp và hạn ôn tập cho lặp lại ngắt quãng; từ cũ ở hộp 0 và đến hạn ngay. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `saved_words` ADD COLUMN `reviewBox` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `saved_words` ADD COLUMN `dueAt` INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** v5 -> v6: thêm bộ từ và bảng nối từ với bộ; từ cũ chưa thuộc bộ nào. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `decks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL COLLATE NOCASE, `createdAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_decks_name` ON `decks` (`name`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `deck_words` (`deckId` INTEGER NOT NULL, `wordId` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`deckId`, `wordId`), " +
                    "FOREIGN KEY(`deckId`) REFERENCES `decks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                    "FOREIGN KEY(`wordId`) REFERENCES `saved_words`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_deck_words_wordId` ON `deck_words` (`wordId`)")
        }
    }

    val ALL: Array<Migration> =
        arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
}
