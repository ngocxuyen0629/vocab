package com.uit.vocabbuilder.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.uit.vocabbuilder.domain.model.Deck
import com.uit.vocabbuilder.domain.model.DeckResult
import com.uit.vocabbuilder.ui.saved.DeckActions
import com.uit.vocabbuilder.ui.saved.DeckCheckList
import com.uit.vocabbuilder.ui.saved.DeckList
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Test phần thân của các hộp thoại bộ từ, không bọc AlertDialog: trên Robolectric, AlertDialog có OutlinedTextField
 * (kể cả hộp thoại trống chỉ có một ô nhập) làm Compose test chờ mãi không "idle".
 */
@RunWith(RobolectricTestRunner::class)
class DeckDialogsTest {
    @get:Rule
    val rule = createComposeRule()

    private var decks by mutableStateOf(listOf(Deck(1, "IELTS", 2), Deck(2, "Travel")))

    private fun SemanticsNodeInteraction.tap() = performSemanticsAction(SemanticsActions.OnClick)

    private fun create(name: String): DeckResult {
        if (decks.any { it.name == name }) return DeckResult.NameTaken
        decks = decks + Deck(3, name)
        return DeckResult.Saved(3)
    }

    @Test
    fun checkList_togglesDecksAndChecksTheOneJustCreated() {
        var checked by mutableStateOf(listOf(1L))
        rule.setContent {
            VocabBuilderTheme { Column { DeckCheckList(decks, checked, { checked = it }, ::create) } }
        }
        rule.onNodeWithText("IELTS").assertIsOn().tap()
        rule.onNodeWithText("Travel").assertIsOff().tap()
        rule.waitForIdle()
        assertEquals(listOf(2L), checked)

        rule.onNodeWithText("Tạo").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("Travel")
        rule.onNodeWithText("Tạo").tap()
        rule.onNodeWithText("Đã có bộ cùng tên.").assertExists()

        rule.onNode(hasSetTextAction()).performTextReplacement("Work")
        rule.onNodeWithText("Đã có bộ cùng tên.").assertDoesNotExist()
        rule.onNodeWithText("Tạo").tap()
        rule.waitForIdle()
        assertEquals(listOf(2L, 3L), checked)
        rule.onNodeWithText("Work").assertIsOn()
    }

    @Test
    fun deckList_renamesAndDeletesAfterConfirming() {
        val actions = DeckActions(
            create = ::create,
            rename = { id, name ->
                decks = decks.map { if (it.id == id) it.copy(name = name) else it }
                DeckResult.Saved(id)
            },
            delete = { id ->
                decks = decks.filter { it.id != id }
                true
            },
        )
        rule.setContent { VocabBuilderTheme { Column { DeckList(decks, actions) } } }

        rule.onNodeWithContentDescription("Đổi tên bộ IELTS").tap()
        rule.onNode(hasSetTextAction() and hasText("IELTS")).performTextReplacement("TOEIC")
        rule.onNodeWithText("Lưu").tap()
        rule.waitForIdle()
        assertEquals(listOf("TOEIC", "Travel"), decks.map { it.name })

        rule.onNodeWithContentDescription("Xóa bộ Travel").tap()
        assertEquals(2, decks.size)
        rule.onNodeWithText("Xóa").tap()
        rule.waitForIdle()
        assertEquals(listOf("TOEIC"), decks.map { it.name })
    }
}
