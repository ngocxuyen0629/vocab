package com.uit.vocabbuilder.domain.study

/** Từ của ngày: mỗi ngày một từ cố định trong danh sách, ai mở app cũng thấy cùng từ, không cần mạng. */
object WordOfDay {
    val WORDS: List<String> = listOf(
        "serendipity", "resilient", "ubiquitous", "ephemeral", "meticulous", "eloquent", "pragmatic",
        "candid", "diligent", "ambiguous", "benevolent", "cohesive", "diverse", "elaborate", "frugal",
        "genuine", "hostile", "innovative", "jovial", "keen", "lucid", "mundane", "nostalgia",
        "optimistic", "persevere", "quaint", "reluctant", "sustainable", "tangible", "unanimous",
        "vivid", "whimsical", "zealous", "abundant", "adapt", "authentic", "bias", "capable",
        "contemplate", "deliberate", "empathy", "flourish", "gratitude", "hinder", "inevitable",
        "justify", "leverage", "momentum", "negotiate", "obstacle", "perspective", "reliable",
        "scrutinize", "thrive", "undermine", "versatile", "wander", "yearn", "acquire", "boundary",
        "coincide",
    )

    fun forDay(epochDay: Long): String = WORDS[Math.floorMod(epochDay, WORDS.size.toLong()).toInt()]

    fun forTime(now: Long): String = forDay(Days.epochDay(now))
}
