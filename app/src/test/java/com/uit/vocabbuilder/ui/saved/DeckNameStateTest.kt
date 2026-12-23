package com.uit.vocabbuilder.ui.saved

import com.uit.vocabbuilder.domain.model.DeckResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Bấm "Lưu" ở hộp thoại xếp bộ khi ô tên bộ mới còn chữ. */
class DeckNameStateTest {
    private val created = mutableListOf<String>()

    @Test
    fun `a typed name is created and added to the checked decks`() = runTest {
        val state = DeckNameState()
        state.onNameChange("IELTS")
        assertEquals(listOf(1L, 7L), state.addPending(listOf(1L)) { created += it; DeckResult.Saved(7) })
        assertEquals(listOf("IELTS"), created)
        assertEquals("", state.name)
    }

    @Test
    fun `a blank name creates nothing`() = runTest {
        val state = DeckNameState()
        state.onNameChange("  ")
        assertEquals(listOf(1L), state.addPending(listOf(1L)) { created += it; DeckResult.Saved(7) })
        assertEquals(emptyList<String>(), created)
    }

    @Test
    fun `a rejected name keeps the text and shows the error until edited`() = runTest {
        val state = DeckNameState()
        state.onNameChange("IELTS")
        assertNull(state.addPending(listOf(1L)) { DeckResult.NameTaken })
        assertEquals("IELTS", state.name)
        assertEquals(DeckResult.NameTaken, state.error)
        state.onNameChange("IELTS 2")
        assertNull(state.error)
    }
}
