package com.uit.vocabbuilder.data.local.mapper

import com.uit.vocabbuilder.data.local.dao.QuizStatsRow
import com.uit.vocabbuilder.data.local.dao.WordQuizStatsRow
import com.uit.vocabbuilder.data.local.entity.QuizAnswerEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionEntity
import com.uit.vocabbuilder.data.local.entity.QuizSessionWithAnswers
import com.uit.vocabbuilder.data.local.entity.SavedWord
import com.uit.vocabbuilder.data.local.entity.SearchHistoryEntity
import com.uit.vocabbuilder.domain.model.Definition
import com.uit.vocabbuilder.domain.model.Meaning
import com.uit.vocabbuilder.domain.model.QuizAnswer
import com.uit.vocabbuilder.domain.model.QuizAnswerInput
import com.uit.vocabbuilder.domain.model.QuizSession
import com.uit.vocabbuilder.domain.model.QuizSessionDetail
import com.uit.vocabbuilder.domain.model.QuizStats
import com.uit.vocabbuilder.domain.model.SearchRecord
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.model.WordQuizStats

/** Chuẩn hóa khóa từ. Chỉ gọi trong implementation của repository. */
fun normalizeWord(text: String): String = text.trim().lowercase()

fun SavedWord.toDomain(): Word = Word(
    text = word,
    phonetic = phonetic,
    partOfSpeech = partOfSpeech,
    definition = definition,
    example = example,
    isFavorite = isFavorite,
    isKnown = isKnown,
)

/**
 * Lấy định nghĩa đầu tiên của nghĩa đầu tiên có định nghĩa (mục 4.2 của architecture.md).
 * Trả về null nếu không có gì để lưu.
 */
fun WordDetail.toSavedWord(createdAt: Long): SavedWord? {
    val key = normalizeWord(text)
    if (key.isEmpty()) return null
    val meaning = meanings.firstOrNull { it.definitions.isNotEmpty() } ?: return null
    val definition = meaning.definitions.first()
    return SavedWord(
        word = key,
        phonetic = phonetic,
        partOfSpeech = meaning.partOfSpeech,
        definition = definition.text,
        example = definition.example,
        createdAt = createdAt,
    )
}

/** Từ đã lưu chỉ có một nghĩa và một định nghĩa. */
fun SavedWord.toWordDetail(): WordDetail = WordDetail(
    text = word,
    phonetic = phonetic,
    meanings = listOf(Meaning(partOfSpeech, listOf(Definition(definition, example)))),
)

fun SearchHistoryEntity.toDomain(): SearchRecord = SearchRecord(text = word, searchedAt = searchedAt)

/** Câu trả lời ở vị trí [position]; isCorrect do repository tính, không tin vào UI. */
fun QuizAnswerInput.toEntity(position: Int): QuizAnswerEntity = QuizAnswerEntity(
    sessionId = 0,
    position = position,
    word = normalizeWord(text),
    chosenAnswer = chosenAnswer,
    correctAnswer = correctAnswer,
    isCorrect = chosenAnswer == correctAnswer,
)

fun QuizSessionEntity.toDomain(): QuizSession = QuizSession(
    id = id,
    startedAt = startedAt,
    finishedAt = finishedAt,
    totalQuestions = totalQuestions,
    correctCount = correctCount,
)

fun QuizAnswerEntity.toDomain(): QuizAnswer = QuizAnswer(
    position = position,
    text = word,
    chosenAnswer = chosenAnswer,
    correctAnswer = correctAnswer,
    isCorrect = isCorrect,
)

fun QuizSessionWithAnswers.toDomain(): QuizSessionDetail = QuizSessionDetail(
    session = session.toDomain(),
    answers = answers.sortedBy { it.position }.map { it.toDomain() },
)

fun QuizStatsRow.toDomain(): QuizStats = QuizStats(
    sessionCount = sessionCount,
    totalQuestions = totalQuestions,
    correctCount = correctCount,
    wordsPracticed = wordsPracticed,
    lastFinishedAt = lastFinishedAt,
)

fun WordQuizStatsRow.toDomain(): WordQuizStats =
    WordQuizStats(text = word, attempts = attempts, correctCount = correctCount)
