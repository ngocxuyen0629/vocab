package com.uit.vocabbuilder.data.repository

import com.uit.vocabbuilder.data.backup.BackupCodec
import com.uit.vocabbuilder.data.backup.BackupData
import com.uit.vocabbuilder.data.backup.BackupField
import com.uit.vocabbuilder.data.backup.BackupFormatException
import com.uit.vocabbuilder.data.backup.BackupWord
import com.uit.vocabbuilder.data.local.dao.BackupDao
import com.uit.vocabbuilder.data.local.dao.ImportWord
import com.uit.vocabbuilder.data.local.dao.NotebookSnapshot
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.domain.backup.BackupError
import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.backup.BackupRepository
import com.uit.vocabbuilder.domain.backup.DuplicatePolicy
import com.uit.vocabbuilder.domain.backup.ExportResult
import com.uit.vocabbuilder.domain.backup.ImportResult
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupRepositoryImpl(
    private val dao: BackupDao,
    private val clock: Clock = Clock.SYSTEM,
    private val logger: ErrorLogger = ErrorLogger.ANDROID,
    private val maxBytes: Int = MAX_BYTES,
) : BackupRepository {

    override suspend fun export(format: BackupFormat, open: () -> OutputStream?): ExportResult =
        withContext(Dispatchers.IO) {
            logger.guard("export notebook failed", ExportResult.Failed) {
                val data = dao.snapshot().toBackup()
                val bytes = BackupCodec.encode(data, format).toByteArray()
                val output = open() ?: throw IOException("cannot open output")
                output.use { it.write(bytes) }
                ExportResult.Done(data.words.size)
            }
        }

    override suspend fun import(policy: DuplicatePolicy, open: () -> InputStream?): ImportResult =
        withContext(Dispatchers.IO) {
            logger.guard("import notebook failed", ImportResult.Failed) {
                val data = try {
                    val input = open() ?: throw IOException("cannot open input")
                    BackupCodec.decode(input.use(::readText))
                } catch (e: BackupFormatException) {
                    return@guard ImportResult.Invalid(e.error)
                }
                val now = clock.now()
                val counts = dao.importAll(
                    words = data.words.map { w -> ImportWord(w.word, w.decks) { existing -> w.toEntity(existing, now) } },
                    deckNames = data.decks,
                    replace = policy == DuplicatePolicy.REPLACE,
                    now = now,
                )
                ImportResult.Done(counts.added, counts.replaced, counts.skipped)
            }
        }

    /** Đọc tối đa [maxBytes] để chọn nhầm file lớn (video...) không làm hết bộ nhớ; chỉ nhận UTF-8 hợp lệ. */
    private fun readText(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (bytes.size() + count > maxBytes) throw BackupFormatException(BackupError.TooLarge)
            bytes.write(buffer, 0, count)
        }
        return try {
            // newDecoder() báo lỗi khi gặp byte sai, khác String(bytes) âm thầm thay bằng ký tự lạ.
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        } catch (e: CharacterCodingException) {
            throw BackupFormatException(BackupError.NotABackup)
        }
    }

    private companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
    }
}

private fun NotebookSnapshot.toBackup(): BackupData {
    val names = decks.associate { it.id to it.name }
    val decksOf = deckWords.groupBy({ it.wordId }, { names.getValue(it.deckId) })
    return BackupData(
        words = words.map { w ->
            BackupWord(
                w.word, w.phonetic, w.partOfSpeech, w.definition, w.example, w.audioUrl,
                w.isFavorite, w.isKnown, w.reviewBox, w.dueAt, w.createdAt, decksOf[w.id].orEmpty().sorted(),
            )
        },
        decks = decks.map { it.name },
    )
}

/** Từ đã có trong sổ thì giữ nguyên những mục file không cho biết, để không mất tiến độ học. */
private fun BackupWord.toEntity(existing: SavedWord?, now: Long): SavedWord {
    fun <T> pick(field: BackupField, fromFile: T, fromNotebook: (SavedWord) -> T): T =
        if (existing != null && field in missing) fromNotebook(existing) else fromFile
    return SavedWord(
        word = word,
        phonetic = pick(BackupField.PHONETIC, phonetic) { it.phonetic },
        partOfSpeech = pick(BackupField.PART_OF_SPEECH, partOfSpeech) { it.partOfSpeech },
        definition = definition,
        example = pick(BackupField.EXAMPLE, example) { it.example },
        audioUrl = pick(BackupField.AUDIO_URL, audioUrl) { it.audioUrl },
        isFavorite = pick(BackupField.IS_FAVORITE, isFavorite) { it.isFavorite },
        isKnown = pick(BackupField.IS_KNOWN, isKnown) { it.isKnown },
        reviewBox = pick(BackupField.REVIEW_BOX, reviewBox) { it.reviewBox },
        dueAt = pick(BackupField.DUE_AT, dueAt) { it.dueAt },
        createdAt = pick(BackupField.CREATED_AT, createdAt ?: now) { it.createdAt },
    )
}
