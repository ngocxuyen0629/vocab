package com.uit.vocabbuilder.data.backup

/** CSV theo RFC 4180: ô có dấu phân cách, nháy kép hoặc xuống dòng được bọc trong nháy kép, nháy kép viết đôi. */
internal object Csv {
    fun write(rows: List<List<String>>): String = buildString {
        rows.forEach { row ->
            row.joinTo(this, ",") { cell ->
                if (cell.any { it == ',' || it == ';' || it == '"' || it == '\n' || it == '\r' }) {
                    "\"" + cell.replace("\"", "\"\"") + "\""
                } else {
                    cell
                }
            }
            append("\r\n")
        }
    }

    /** null nếu sai cú pháp: nháy kép không đóng (file bị cắt) hoặc có chữ ngay sau nháy đóng. */
    fun read(text: String, separator: Char): List<List<String>>? {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var i = 0
        fun endCell() {
            row += cell.toString()
            cell.clear()
        }
        fun endRow() {
            endCell()
            rows += row
            row = mutableListOf()
        }
        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' && cell.isEmpty() -> {
                    i++
                    while (true) {
                        if (i >= text.length) return null
                        if (text[i] == '"') {
                            if (text.getOrNull(i + 1) != '"') break
                            i++
                        }
                        cell.append(text[i++])
                    }
                    val next = text.getOrNull(i + 1)
                    if (next != null && next != separator && next != '\n' && next != '\r') return null
                }
                c == separator -> endCell()
                c == '\n' -> endRow()
                c == '\r' -> {
                    if (text.getOrNull(i + 1) == '\n') i++
                    endRow()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
