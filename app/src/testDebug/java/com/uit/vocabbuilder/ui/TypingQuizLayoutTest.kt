package com.uit.vocabbuilder.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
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
        show(DpSize(320.dp, 380.dp))
        listOf("Kiểm tra", "Không biết").forEach { assertOnScreen(rule.onNodeWithText(it, ignoreCase = true)) }
    }

    /**
     * Xoay ngang: màn cao 411dp, trừ thanh trạng thái 24dp và bàn phím 200dp. Không đủ chỗ cho cả nút, nhưng ô
     * nhập phải còn thấy và còn focus (mất focus thì bàn phím đóng lại ngay), nút thì cuộn tới được.
     */
    @Test
    fun answerFieldStaysVisibleAndFocusedInLandscape() {
        show(DpSize(320.dp, 387.dp))
        val field = rule.onNode(hasSetTextAction())
        field.performSemanticsAction(SemanticsActions.RequestFocus)
        rule.waitForIdle()
        size = DpSize(320.dp, 187.dp)
        rule.waitForIdle()
        field.assertIsFocused()
        assertOnScreen(field)

        field.performTextInput("word")
        listOf("Kiểm tra", "Không biết").forEach {
            assertOnScreen(rule.onNodeWithText(it, ignoreCase = true).performScrollTo())
        }
    }

    private var size by mutableStateOf(DpSize.Zero)

    private fun show(initial: DpSize) {
        size = initial
        val question = TypingQuestion("word", "Một câu ví dụ rất dài có _____ ở giữa. ".repeat(8), "Nghĩa dài. ".repeat(20))
        rule.setContent {
            VocabBuilderTheme {
                Box(Modifier.size(size).testTag("screen")) {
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
    }

    /** Nằm trọn trong phần dưới thanh đầu (thanh đầu thu gọn cao 52dp) và trên bàn phím. */
    private fun assertOnScreen(node: SemanticsNodeInteraction) {
        val screen = rule.onNodeWithTag("screen").getUnclippedBoundsInRoot()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue(
            "$bounds trong $screen",
            bounds.top >= screen.top + 52.dp && bounds.bottom <= screen.bottom && bounds.bottom - bounds.top > 30.dp,
        )
    }
}
