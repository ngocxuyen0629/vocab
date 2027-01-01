package com.uit.vocabbuilder.domain.repository

interface PhraseRepository {
    /**
     * Cụm thường dùng với [word]: cụm động từ / đi với giới từ ("subscribe to"), và cụm kết hợp theo
     * [partsOfSpeech] ("final decision", "heavy rain"). Không ném exception: lỗi thì danh sách rỗng.
     */
    suspend fun phrases(word: String, partsOfSpeech: Set<String>): List<String>

    /** Không có nguồn cụm từ (test, preview). */
    object None : PhraseRepository {
        override suspend fun phrases(word: String, partsOfSpeech: Set<String>) = emptyList<String>()
    }
}
