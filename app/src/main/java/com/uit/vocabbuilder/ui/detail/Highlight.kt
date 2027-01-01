package com.uit.vocabbuilder.ui.detail

/**
 * Vị trí của [word] trong [text], kể cả dạng biến đổi thường gặp (subscribes, subscribed, studies,
 * running, making). Dạng bất quy tắc (ran, went) không nhận ra.
 */
fun headwordRanges(text: String, word: String): List<IntRange> {
    val base = word.trim().lowercase()
    if (base.isEmpty()) return emptyList()
    val forms = buildList {
        add(Regex.escape(base) + "(?:s|es|d|ed|ing|r|er|rs|ers)?")
        val stem = Regex.escape(base.dropLast(1))
        when {
            base.endsWith("e") -> add("$stem(?:ing|able)")
            base.endsWith("y") -> add("$stem(?:ies|ied|ier|iest|ily)")
        }
        // Gấp đôi phụ âm cuối: run -> running, stop -> stopped.
        val last = base.last()
        if (base.length >= 3 && last !in "aeiouwxy" && base[base.length - 2] in "aeiou") {
            add(Regex.escape(base) + Regex.escape(last.toString()) + "(?:ed|ing|er|ers)")
        }
    }
    return Regex("(?<![\\p{L}])(?:${forms.joinToString("|")})(?![\\p{L}])", RegexOption.IGNORE_CASE)
        .findAll(text)
        .map { it.range }
        .toList()
}
