package com.uit.vocabbuilder.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.domain.SpeechStatus
import com.uit.vocabbuilder.ui.quiz.QuizMode
import com.uit.vocabbuilder.ui.quiz.TypingQuestion
import com.uit.vocabbuilder.ui.quiz.TypingQuizContent
import com.uit.vocabbuilder.ui.quiz.TypingQuizState
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TypingQuizLayoutTest {
    @get:Rule
    val rule = createComposeRule()

    /** Phần màn còn lại trên máy nhỏ khi bàn phím mở, với câu ví dụ và nghĩa dài phải cuộn. */
    @Test
    fun buttonsStayVisibleAboveTheKeyboard() {
        val question = TypingQuestion("word", "Một câu ví dụ rất dài có _____ ở giữa. ".repeat(8), "Nghĩa dài. ".repeat(20))
        rule.setContent {
            VocabBuilderTheme {
                Box(Modifier.size(320.dp, 380.dp).testTag("screen")) {
                    TypingQuizContent(
                        mode = QuizMode.FILL_BLANK,
                        state = TypingQuizState.Playing(listOf(question)),
                        speech = SpeechStatus.READY,
                        onSubmit = {}, onSkip = {}, onNext = {}, onRestart = {},
                        onSpeak = {}, onRecheckSpeech = {}, onBack = {}, onSearchWords = {},
                    )
                }
            }
        }
        val screen = rule.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        listOf("Kiểm tra", "Không biết").forEach { label ->
            val button = rule.onNodeWithText(label, ignoreCase = true).getUnclippedBoundsInRoot()
            assertTrue("$label: $button", button.bottom <= screen.bottom && button.bottom - button.top > 30.dp)
        }
    }
}
