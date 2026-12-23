package com.uit.vocabbuilder.data.repository

import android.database.sqlite.SQLiteException
import com.uit.vocabbuilder.data.FakeClock
import com.uit.vocabbuilder.data.RecordingLogger
import com.uit.vocabbuilder.data.inMemoryDb
import com.uit.vocabbuilder.data.local.dao.BackupDao
import com.uit.vocabbuilder.data.local.dao.NotebookSnapshot
import com.uit.vocabbuilder.data.local.database.AppDatabase
import com.uit.vocabbuilder.data.local.entity.DeckEntity
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.domain.backup.BackupError
import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.backup.DuplicatePolicy
import com.uit.vocabbuilder.domain.backup.ExportResult
import com.uit.vocabbuilder.domain.backup.ImportResult
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupRepositoryImplTest {
    private lateinit var source: AppDatabase
    private lateinit var target: AppDatabase
    private val logger = RecordingLogger()
    private val clock = FakeClock(5_000)

    @Before
    fun setUp() {
        source = inMemoryDb()
        target = inMemoryDb()
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    private fun repo(dao: BackupDao, maxBytes: Int = 1_000_000) = BackupRepositoryImpl(dao, clock, logger, maxBytes)

    private suspend fun export(format: BackupFormat): ByteArray {
        val out = ByteArrayOutputStream()
        assertEquals(ExportResult.Done(source.backupDao().words().size), repo(source.backupDao()).export(format) { out })
        return out.toByteArray()
    }

    private suspend fun import(bytes: ByteArray, policy: DuplicatePolicy = DuplicatePolicy.SKIP) =
        repo(target.backupDao()).import(policy) { bytes.inputStream() }

    private suspend fun fillSource() {
        val dao = source.wordDao()
        dao.insert(
            SavedWord(
                word = "resilient", phonetic = "/rɪˈzɪliənt/", partOfSpeech = "adjective",
                definition = "Able to recover, \"bounce back\";\nquickly.\r\n  Dòng hai ", example = "She's resilient, isn't she?",
                audioUrl = "https://example.com/a.mp3", isFavorite = true, isKnown = true, reviewBox = 4, dueAt = 1_766_400_000_000,
                createdAt = 1_766_000_000_000,
            ),
        )
        dao.insert(SavedWord(word = "naïve", definition = "ngây thơ 🙂", createdAt = 7))
        dao.insert(SavedWord(word = "=sum", definition = "\\ ; ,", reviewBox = 6, createdAt = 8))
        val decks = source.deckDao()
        val a = decks.insert(DeckEntity(name = "Công việc; \\ khác", createdAt = 1))
        val b = decks.insert(DeckEntity(name = "IELTS", createdAt = 1))
        decks.setDecksOf("resilient", setOf(a, b))
        decks.setDecksOf("naïve", setOf(b))
    }

    /** Nội dung không phụ thuộc id. */
    private suspend fun AppDatabase.content(): Pair<List<SavedWord>, Set<Pair<String, String>>> {
        val s: NotebookSnapshot = backupDao().snapshot()
        val words = s.words.associate { it.id to it.word }
        val decks = s.decks.associate { it.id to it.name }
        return s.words.map { it.copy(id = 0) } to
            s.deckWords.map { words.getValue(it.wordId) to decks.getValue(it.deckId) }.toSet()
    }

    @Test
    fun jsonRoundTrip_restoresEverythingIncludingEmptyDecks() = runTest {
        fillSource()
        source.deckDao().insert(DeckEntity(name = "Trống", createdAt = 1))

        assertEquals(ImportResult.Done(3, 0, 0), import(export(BackupFormat.JSON)))
        assertEquals(source.content(), target.content())
        assertEquals(source.deckDao().getAll().map { it.name }, target.deckDao().getAll().map { it.name })
    }

    @Test
    fun csvRoundTrip_restoresWordsAndDecks() = runTest {
        fillSource()
        assertEquals(ImportResult.Done(3, 0, 0), import(export(BackupFormat.CSV)))
        assertEquals(source.content(), target.content())
    }

    @Test
    fun emptyNotebookRoundTrips() = runTest {
        for (format in BackupFormat.entries) assertEquals(ImportResult.Done(0, 0, 0), import(export(format)))
    }

    @Test
    fun duplicates_areSkippedOrReplaced() = runTest {
        fillSource()
        val file = export(BackupFormat.JSON)
        val mine = target.deckDao().insert(DeckEntity(name = "Của tôi", createdAt = 1))
        // Tên bộ khác hoa thường vẫn là một bộ.
        target.deckDao().insert(DeckEntity(name = "ielts", createdAt = 1))
        target.wordDao().insert(SavedWord(word = "resilient", definition = "mine", createdAt = 99))
        target.deckDao().setDecksOf("resilient", setOf(mine))

        assertEquals(ImportResult.Done(added = 2, replaced = 0, skipped = 1), import(file))
        assertEquals("mine", target.wordDao().getByWord("resilient")!!.definition)
        assertEquals(setOf("resilient" to "Của tôi", "naïve" to "ielts"), target.content().second)

        assertEquals(ImportResult.Done(added = 0, replaced = 3, skipped = 0), import(file, DuplicatePolicy.REPLACE))
        val word = target.wordDao().getByWord("resilient")!!
        assertEquals(4, word.reviewBox)
        assertEquals(1_766_000_000_000, word.createdAt)
        // Gộp thêm bộ trong file, không gỡ bộ đã xếp trên máy.
        assertEquals(
            setOf("Của tôi", "ielts", "Công việc; \\ khác"),
            target.content().second.filter { it.first == "resilient" }.map { it.second }.toSet(),
        )
        assertEquals(3, target.deckDao().getAll().size)
    }

    @Test
    fun brokenFiles_areRejectedAndLeaveDataUntouched() = runTest {
        target.wordDao().insert(SavedWord(word = "keep", definition = "me", createdAt = 1))
        val before = target.content()
        fillSource()
        val json = export(BackupFormat.JSON).decodeToString()
        val csv = export(BackupFormat.CSV).decodeToString()
        fun jsonOf(vararg words: String) = """{"format":"vocab-builder","version":1,"words":[${words.joinToString()}]}"""
        val good = """{"word":"a","definition":"b"}"""

        val cases = mapOf(
            "" to BackupError.NotABackup,
            "hello world" to BackupError.NotABackup,
            "[]" to BackupError.NotABackup,
            "{}" to BackupError.NotABackup,
            """{"format":"other","version":1,"words":[]}""" to BackupError.NotABackup,
            """{"format":"vocab-builder","version":2,"words":[]}""" to BackupError.NewerVersion,
            json.dropLast(json.length / 3) to BackupError.NotABackup,
            jsonOf(good, """{"word":"x"}""") to BackupError.BadWord(2),
            jsonOf(good, "null") to BackupError.BadWord(2),
            jsonOf("""{"word":"x","definition":"y","reviewBox":7}""") to BackupError.BadWord(1),
            jsonOf("""{"word":"x","definition":"y","dueAt":"soon"}""") to BackupError.NotABackup,
            "a,b\n1,2" to BackupError.NotABackup,
            csv.take(csv.indexOf("bounce")) to BackupError.NotABackup,
            "word,definition\na,b\nc," to BackupError.BadWord(2),
            "word,definition,dueAt\na,b,1.7E+12" to BackupError.BadWord(1),
            "word,definition,isKnown\na,b,maybe" to BackupError.BadWord(1),
            "word,definition\na,b,c" to BackupError.BadWord(1),
        )
        cases.forEach { (text, error) ->
            for (policy in DuplicatePolicy.entries) {
                assertEquals(text, ImportResult.Invalid(error), import(text.toByteArray(), policy))
            }
        }
        // Ảnh, hoặc CSV lưu bằng bảng mã khác UTF-8.
        assertEquals(ImportResult.Invalid(BackupError.NotABackup), import(byteArrayOf(-1, -40, -1, 0, 16)))
        assertEquals(
            ImportResult.Invalid(BackupError.TooLarge),
            repo(target.backupDao(), maxBytes = 10).import(DuplicatePolicy.SKIP) { ByteArray(11).inputStream() },
        )
        assertEquals(before, target.content())
    }

    @Test
    fun csvEditedByHandOrByExcel_isAccepted() = runTest {
        val text = "\uFEFFDefinition;Word;isFavorite\r\n\"a fruit; red\"; Apple ;TRUE\r\n;;\r\nan animal;cat\r\n"
        assertEquals(ImportResult.Done(2, 0, 0), import(text.toByteArray()))
        val apple = target.wordDao().getByWord("apple")!!
        assertEquals("a fruit; red", apple.definition)
        assertEquals(true, apple.isFavorite)
        assertEquals(5_000L, apple.createdAt)
    }

    @Test
    fun csvTimes_areTextSoSpreadsheetsKeepThem_andOldNumbersStillWork() = runTest {
        fillSource()
        val csv = export(BackupFormat.CSV).decodeToString()
        assertFalse(csv, Regex("""\d{12,}""").containsMatchIn(csv))

        val text = "word,definition,dueAt,createdAt\na,b,2026-12-23T10:00:00Z,1766000000123\nc,d,2026-12-23T10:00:00.250Z,"
        assertEquals(ImportResult.Done(2, 0, 0), import(text.toByteArray()))
        val a = target.wordDao().getByWord("a")!!
        assertEquals(1_798_020_000_000, a.dueAt)
        assertEquals(1_766_000_000_123, a.createdAt)
        assertEquals(1_798_020_000_250, target.wordDao().getByWord("c")!!.dueAt)

        for (bad in listOf("2026-13-01T10:00:00Z", "2026-12-23", "23/12/2026", "1.766E+12")) {
            val result = import("word,definition,dueAt\nx,y,$bad".toByteArray())
            assertEquals(bad, ImportResult.Invalid(BackupError.BadWord(1)), result)
        }
    }

    @Test
    fun replace_keepsWhatTheFileDoesNotHave() = runTest {
        val mine = SavedWord(
            word = "apple", phonetic = "/ˈæpl/", partOfSpeech = "noun", definition = "old", example = "An apple.",
            audioUrl = "https://example.com/a.mp3", isFavorite = true, isKnown = true, reviewBox = 5, dueAt = 900, createdAt = 100,
        )
        val id = target.wordDao().insert(mine)
        suspend fun replaceWith(text: String): SavedWord {
            assertEquals(ImportResult.Done(0, 1, 0), import(text.toByteArray(), DuplicatePolicy.REPLACE))
            return target.wordDao().getByWord("apple")!!
        }

        assertEquals(mine.copy(id = id, definition = "new"), replaceWith("word,definition\napple,new"))
        assertEquals(
            mine.copy(id = id, definition = "json"),
            replaceWith("""{"format":"vocab-builder","version":1,"words":[{"word":"apple","definition":"json"}]}"""),
        )
        // Cờ và số để trống là không cho biết; ví dụ để trống là từ không có ví dụ.
        assertEquals(
            mine.copy(id = id, definition = "x", example = null, isKnown = false),
            replaceWith("word,definition,example,isFavorite,isKnown,reviewBox,dueAt\napple,x,,,false,,"),
        )
    }

    @Test
    fun replaceWithAFullBackup_alsoRestoresEmptyValues() = runTest {
        source.wordDao().insert(SavedWord(word = "apple", definition = "d", createdAt = 1))
        for (format in BackupFormat.entries) {
            target.wordDao().deleteByWord("apple")
            target.wordDao().insert(
                SavedWord(word = "apple", phonetic = "/x/", definition = "old", example = "e", isFavorite = true, reviewBox = 3, dueAt = 9, createdAt = 2),
            )
            assertEquals(ImportResult.Done(0, 1, 0), import(export(format), DuplicatePolicy.REPLACE))
            assertEquals("$format", source.content(), target.content())
        }
    }

    @Test
    fun databaseErrorDuringImport_rollsBack() = runTest {
        fillSource()
        val file = export(BackupFormat.JSON)
        target.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER boom BEFORE INSERT ON deck_words WHEN (SELECT COUNT(*) FROM saved_words) >= 2 " +
                "BEGIN SELECT RAISE(ABORT, 'boom'); END",
        )
        // linkWords dùng OR IGNORE nhưng RAISE(ABORT) vẫn làm hỏng câu lệnh.
        assertEquals(ImportResult.Failed, import(file))
        assertEquals(emptyList<SavedWord>(), target.backupDao().words())
        assertEquals(emptyList<DeckEntity>(), target.backupDao().decks())
    }

    @Test
    fun unreadableStreamsAndDatabaseErrorsAreReported() = runTest {
        assertEquals(ImportResult.Failed, repo(target.backupDao()).import(DuplicatePolicy.SKIP) { null })
        assertEquals(ExportResult.Failed, repo(source.backupDao()).export(BackupFormat.CSV) { throw FileNotFoundException() })

        // Đọc DB lỗi thì không mở file, để không xóa trắng bản sao lưu cũ đang được ghi đè.
        val broken = object : BackupDao by source.backupDao() {
            override suspend fun snapshot(): NotebookSnapshot = throw SQLiteException("corrupt")
        }
        var opened = false
        assertEquals(
            ExportResult.Failed,
            repo(broken).export(BackupFormat.JSON) {
                opened = true
                ByteArrayOutputStream()
            },
        )
        assertFalse(opened)
        assertEquals(3, logger.errors.size)
    }
}
