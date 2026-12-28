package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class SampleSpansTest {
    @Test
    fun `each sample has one step, also next to an equal one`() {
        assertEquals(
            listOf(span(0L..10L, "up"), span(10L..20L, "up"), span(30L..40L, "down")),
            sampleSpans(samplesOf(0L to "up", 10L to "up", 20L to null, 30L to "down"), step = 10),
        )
    }

    @Test
    fun `a sample ends where the next one starts`() {
        assertEquals(
            listOf(span(0L..4L, "up"), span(4L..14L, "down")),
            sampleSpans(samplesOf(0L to "up", 4L to "down"), step = 10),
        )
    }

    private fun span(
        time: LongRange,
        value: String,
    ) = StateSpan(start = time.first, end = time.last, value = value)

    private fun samplesOf(vararg samples: Pair<Long, String?>) =
        samples.map { (time, value) -> TimedValue(time, value) }
}
