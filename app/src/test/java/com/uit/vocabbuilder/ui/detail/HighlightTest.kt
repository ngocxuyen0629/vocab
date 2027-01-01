package com.uit.vocabbuilder.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class HighlightTest {
    private fun matched(text: String, word: String) = headwordRanges(text, word).map { text.substring(it) }

    @Test
    fun `finds the word and its common forms only`() {
        assertEquals(listOf("Subscribe", "subscribed", "subscribers"), matched("Subscribe! I subscribed; 10 subscribers.", "subscribe"))
        assertEquals(listOf("studies", "study"), matched("She studies; we study.", "study"))
        assertEquals(listOf("running", "run"), matched("running a run in the rune", "run"))
        assertEquals(listOf("making"), matched("making a mak", "make"))
        assertEquals(emptyList<String>(), matched("category", "cat"))
    }
}
