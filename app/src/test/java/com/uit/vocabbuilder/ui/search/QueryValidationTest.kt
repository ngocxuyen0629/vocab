package com.uit.vocabbuilder.ui.search

import org.junit.Assert.assertEquals
import org.junit.Test

class QueryValidationTest {

    @Test
    fun `blank input is empty`() {
        assertEquals(QueryValidation.Empty, validateQuery(""))
        assertEquals(QueryValidation.Empty, validateQuery("   "))
    }

    @Test
    fun `trims and collapses spaces`() {
        assertEquals(QueryValidation.Valid("hello"), validateQuery("  hello "))
        assertEquals(QueryValidation.Valid("ice cream"), validateQuery("ice   cream"))
    }

    @Test
    fun `accepts hyphen and apostrophe inside words`() {
        assertEquals(QueryValidation.Valid("well-being"), validateQuery("well-being"))
        assertEquals(QueryValidation.Valid("o'clock"), validateQuery("o'clock"))
    }

    @Test
    fun `rejects digits, symbols and non latin letters`() {
        listOf("123", "hello!", "-hello", "xin chào", "a--b").forEach {
            assertEquals(it, QueryValidation.Invalid, validateQuery(it))
        }
    }
}
