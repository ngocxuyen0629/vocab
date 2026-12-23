package com.uit.vocabbuilder.data.backup

import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import com.uit.vocabbuilder.data.local.mapper.normalizeWord
import com.uit.vocabbuilder.domain.backup.BackupError
import com.uit.vocabbuilder.domain.backup.BackupFormat
import com.uit.vocabbuilder.domain.model.ReviewSchedule

/** Một từ trong file sao lưu, đã kiểm tra hợp lệ. */
data class BackupWord(
    val word: String,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val definition: String,
    val example: String? = null,
    val audioUrl: String? = null,
    val isFavorite: Boolean = false,
    val isKnown: Boolean = false,
    val reviewBox: Int = 0,
    val dueAt: Long = 0,
    /** null nếu file không ghi (vd. CSV tự soạn): dùng thời điểm nhập. */
    val createdAt: Long? = null,
    val decks: List<String> = emptyList(),
)

/** [decks] gồm cả bộ chưa có từ nào (CSV không ghi được những bộ này). */
data class BackupData(val words: List<BackupWord>, val decks: List<String> = emptyList())

class BackupFormatException(val error: BackupError) : Exception(error.toString())

/** Đổi sổ từ ra chữ và ngược lại; không đụng DB hay file. Đọc sai thì ném [BackupFormatException]. */
object BackupCodec {
    private const val FORMAT = "vocab-builder"
    private const val VERSION = 1
    private const val BOM = "\uFEFF"
    private val COLUMNS = listOf(
        "word", "phonetic", "partOfSpeech", "definition", "example", "audioUrl",
        "isFavorite", "isKnown", "reviewBox", "dueAt", "createdAt", "decks",
    )

    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    fun encode(data: BackupData, format: BackupFormat): String = when (format) {
        BackupFormat.JSON -> gson.toJson(
            FileJson(FORMAT, VERSION, data.decks, data.words.map { it.toJson() }),
        )
        // BOM để Excel nhận ra UTF-8, không thì phiên âm và tiếng Việt bị lỗi chữ.
        BackupFormat.CSV -> BOM + Csv.write(listOf(COLUMNS) + data.words.map { it.toCells() })
    }

    fun decode(text: String): BackupData {
        val content = text.removePrefix(BOM)
        return if (content.trimStart().startsWith("{")) decodeJson(content) else decodeCsv(content)
    }

    // ---- JSON ----

    /** Mọi trường đều nullable vì Gson không kiểm tra null của Kotlin. */
    private data class FileJson(
        val format: String?,
        val version: Int?,
        val decks: List<String?>?,
        val words: List<WordJson?>?,
    )

    private data class WordJson(
        val word: String?,
        val phonetic: String?,
        val partOfSpeech: String?,
        val definition: String?,
        val example: String?,
        val audioUrl: String?,
        val isFavorite: Boolean?,
        val isKnown: Boolean?,
        val reviewBox: Int?,
        val dueAt: Long?,
        val createdAt: Long?,
        val decks: List<String?>?,
    )

    private fun BackupWord.toJson() = WordJson(
        word, phonetic, partOfSpeech, definition, example, audioUrl,
        isFavorite, isKnown, reviewBox, dueAt, createdAt, decks,
    )

    private fun decodeJson(text: String): BackupData {
        val file = try {
            gson.fromJson(text, FileJson::class.java)
        } catch (e: JsonParseException) {
            null
        }
        if (file == null || file.format != FORMAT || file.version == null || file.words == null) {
            fail(BackupError.NotABackup)
        }
        if (file.version > VERSION) fail(BackupError.NewerVersion)
        val words = file.words.mapIndexed { index, w ->
            validate(
                position = index + 1,
                word = w?.word,
                phonetic = w?.phonetic,
                partOfSpeech = w?.partOfSpeech,
                definition = w?.definition,
                example = w?.example,
                audioUrl = w?.audioUrl,
                isFavorite = w?.isFavorite ?: false,
                isKnown = w?.isKnown ?: false,
                reviewBox = w?.reviewBox ?: 0,
                dueAt = w?.dueAt ?: 0,
                createdAt = w?.createdAt,
                decks = w?.decks.orEmpty().filterNotNull(),
            )
        }
        return BackupData(words, cleanDecks(file.decks.orEmpty().filterNotNull()))
    }

    // ---- CSV ----

    private fun BackupWord.toCells(): List<String> = listOf(
        word, phonetic.orEmpty(), partOfSpeech.orEmpty(), definition, example.orEmpty(), audioUrl.orEmpty(),
        isFavorite.toString(), isKnown.toString(), reviewBox.toString(), dueAt.toString(),
        createdAt?.toString().orEmpty(),
        decks.joinToString(";") { it.replace("\\", "\\\\").replace(";", "\\;") },
    )

    private fun decodeCsv(text: String): BackupData {
        // Excel ở máy dùng dấu phẩy thập phân (vd. tiếng Việt) lưu CSV bằng dấu chấm phẩy.
        val header = text.lineSequence().firstOrNull().orEmpty()
        val separator = if (',' !in header && ';' in header) ';' else ','
        val rows = Csv.read(text, separator) ?: fail(BackupError.NotABackup)
        val columns = rows.firstOrNull().orEmpty().map { it.trim().lowercase() }
        if ("word" !in columns || "definition" !in columns) fail(BackupError.NotABackup)

        // Dòng trống (vd. cuối file) được bỏ qua nhưng vẫn tính vào số thứ tự để người dùng tìm đúng dòng.
        val words = rows.drop(1).mapIndexedNotNull { index, cells ->
            if (cells.all { it.isBlank() }) return@mapIndexedNotNull null
            val position = index + 1
            if (cells.size > columns.size) fail(BackupError.BadWord(position))
            fun cell(name: String): String? =
                cells.getOrNull(columns.indexOf(name.lowercase()))?.takeIf { it.isNotBlank() }
            fun number(name: String): Long? =
                cell(name)?.let { it.trim().toLongOrNull() ?: fail(BackupError.BadWord(position)) }
            fun flag(name: String): Boolean = when (cell(name)?.trim()?.lowercase()) {
                null, "false", "0" -> false
                "true", "1" -> true
                else -> fail(BackupError.BadWord(position))
            }
            validate(
                position = position,
                word = cell("word"),
                phonetic = cell("phonetic"),
                partOfSpeech = cell("partOfSpeech"),
                definition = cell("definition"),
                example = cell("example"),
                audioUrl = cell("audioUrl"),
                isFavorite = flag("isFavorite"),
                isKnown = flag("isKnown"),
                reviewBox = number("reviewBox")?.let { if (it in 0..ReviewSchedule.MAX_BOX) it.toInt() else -1 } ?: 0,
                dueAt = number("dueAt") ?: 0,
                createdAt = number("createdAt"),
                decks = cell("decks")?.let(::splitDecks).orEmpty(),
            )
        }
        return BackupData(words)
    }

    /** Tách theo ';' chưa bị escape bằng '\'. */
    private fun splitDecks(text: String): List<String> {
        val names = mutableListOf(StringBuilder())
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '\\' && i + 1 < text.length -> names.last().append(text[++i])
                c == ';' -> names += StringBuilder()
                else -> names.last().append(c)
            }
            i++
        }
        return names.map { it.toString() }
    }

    // ---- Kiểm tra chung ----

    private fun validate(
        position: Int,
        word: String?,
        phonetic: String?,
        partOfSpeech: String?,
        definition: String?,
        example: String?,
        audioUrl: String?,
        isFavorite: Boolean,
        isKnown: Boolean,
        reviewBox: Int,
        dueAt: Long,
        createdAt: Long?,
        decks: List<String>,
    ): BackupWord {
        val key = normalizeWord(word.orEmpty())
        val valid = key.isNotEmpty() && !definition.isNullOrBlank() &&
            reviewBox in 0..ReviewSchedule.MAX_BOX && dueAt >= 0 && (createdAt == null || createdAt >= 0)
        if (!valid) fail(BackupError.BadWord(position))
        return BackupWord(
            key, phonetic, partOfSpeech, definition.orEmpty(), example, audioUrl,
            isFavorite, isKnown, reviewBox, dueAt, createdAt, cleanDecks(decks),
        )
    }

    private fun cleanDecks(names: List<String>): List<String> =
        names.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

    private fun fail(error: BackupError): Nothing = throw BackupFormatException(error)
}
