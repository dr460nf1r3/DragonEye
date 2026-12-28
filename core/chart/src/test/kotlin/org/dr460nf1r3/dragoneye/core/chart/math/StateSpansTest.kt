package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class StateSpansTest {
    @Test
    fun `a state lasts until the next sample`() {
        assertEquals(
            listOf(spanOf(0L..10, "up"), spanOf(10L..20, "down"), spanOf(20L..25, "up")),
            stateSpans(samplesOf("up", "down", "up"), end = 25, isMergingEqualValues = true),
        )
    }

    @Test
    fun `equal states are one span only if the panel merges them`() {
        val samples = samplesOf(1.0, 1.0, 0.0)

        assertEquals(
            listOf(spanOf(0L..20, 1.0), spanOf(20L..30, 0.0)),
            stateSpans(samples, end = 30, isMergingEqualValues = true),
        )
        assertEquals(3, stateSpans(samples, end = 30, isMergingEqualValues = false).size)
    }

    @Test
    fun `a missing sample ends the state`() {
        assertEquals(
            listOf(spanOf(0L..10, "up"), spanOf(20L..30, "up")),
            stateSpans(samplesOf("up", null, "up"), end = 30, isMergingEqualValues = true),
        )
    }

    @Test
    fun `has no span after the end or without samples`() {
        assertEquals(
            listOf(spanOf(0L..5, "up")),
            stateSpans(samplesOf("up", "down"), end = 5, isMergingEqualValues = true),
        )
        assertEquals(
            emptyList<StateSpan<String>>(),
            stateSpans(emptyList<TimedValue<String>>(), end = 5, isMergingEqualValues = true),
        )
    }

    private fun <T> spanOf(
        time: LongRange,
        value: T,
    ) = StateSpan(start = time.first, end = time.last, value = value)
}
