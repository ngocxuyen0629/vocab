package com.uit.vocabbuilder.ui.common

import com.uit.vocabbuilder.domain.model.WordCounts
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyRulesTest {

    @Test
    fun emptyNotebook_cannotStudy() {
        assertFalse(StudyRules.canFlashcard(WordCounts(total = 0)))
        assertFalse(StudyRules.canQuiz(WordCounts(total = 0)))
    }

    @Test
    fun oneWord_flashcardOnly() {
        assertTrue(StudyRules.canFlashcard(WordCounts(total = 1)))
        assertFalse(StudyRules.canQuiz(WordCounts(total = 1)))
    }

    @Test
    fun twoWords_canQuiz() {
        assertTrue(StudyRules.canQuiz(WordCounts(total = StudyRules.QUIZ_MIN_WORDS)))
    }

    @Test
    fun usesWholeNotebook_notCurrentFilter() {
        // Thẻ lật / Trắc nghiệm học cả sổ, nên chỉ xét tổng, không xét số đã biết hay yêu thích.
        assertTrue(StudyRules.canQuiz(WordCounts(total = 5, known = 5, favorite = 0)))
    }
}
