package com.uit.vocabbuilder.ui.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressChartsTest {
    @Test
    fun `axis ticks are whole numbers that cover the maximum with at most four steps`() {
        assertEquals(listOf(0, 1), countTicks(0))
        assertEquals(listOf(0, 1, 2, 3), countTicks(3))
        assertEquals(listOf(0, 2, 4, 6), countTicks(5))
        assertEquals(listOf(0, 20, 40, 60), countTicks(50))
        for (max in 1..5_000) {
            val ticks = countTicks(max)
            assertTrue("$max: $ticks", ticks.last() >= max && ticks.size in 2..5)
        }
    }

    @Test
    fun `day label does not shift with the device time zone`() {
        assertEquals("23/12", dayLabel(20_810))
    }
}
