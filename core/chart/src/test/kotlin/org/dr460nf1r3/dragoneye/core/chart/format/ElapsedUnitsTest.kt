package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The units that write a duration in parts. The cases are ported from
 * packages/grafana-data/src/valueFormats/dateTimeFormatters.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ElapsedUnitsTest {
    @Test
    fun `a duration has one part more than decimals`() {
        assertEquals("0 milliseconds", text("dtdurationms", 0.0, 0))
        assertEquals("1 millisecond", text("dtdurationms", 1.0, 0))
        assertEquals("1 millisecond ago", text("dtdurationms", -1.0, 0))
        assertEquals("1 minute", text("dtdurationms", 100_000.0))
        assertEquals("1 second", text("dtdurations", 1.0, 0))
        assertEquals("1 day, 12 hours, 0 minutes", text("dtdurations", 1.5 * 86_400, 2))
        assertEquals("1 year", text("dtdurationms", 38_898_367_008.0, 0))
        assertEquals("1 year, 2 months", text("dtdurationms", 38_898_367_008.0, 1))
        assertEquals(
            "1 year, 2 months, 3 weeks, 4 days, 5 hours, 6 minutes, 7 seconds, 8 milliseconds",
            text("dtdurationms", 38_898_367_008.0, 20),
        )
        assertEquals(
            "1 year, 2 months, 0 weeks, 3 days, 4 hours, 5 minutes, 6 seconds, 7 milliseconds",
            text("dtdurationms", 36_993_906_007.0, 8),
        )
    }

    @Test
    fun `a duration below a millisecond is not empty`() {
        assertEquals("0.5 milliseconds", text("dtdurationms", 0.5, 1))
        assertEquals("1 millisecond", text("dtdurationms", 0.9999, 0))
        assertEquals("1.0 millisecond", text("dtdurationms", 0.9999, 1))
        assertEquals("0.5 milliseconds ago", text("dtdurationms", -0.5, 1))
        assertEquals("0.400 milliseconds", text("dtdurations", 0.0004, 0))
    }

    @Test
    fun `a clock counts up to days`() {
        assertEquals("00:00:01", text("dthms", 1.0))
        assertEquals("00:00:01 ago", text("dthms", -1.0))
        assertEquals("23:59:59", text("dtdhms", 86_399.0))
        assertEquals("1 d 00:00:00", text("dtdhms", 86_400.0))
        assertEquals("13 d 15:43:31", text("dtdhms", 1_179_811.0))
        assertEquals("13 d 15:43:31 ago", text("dtdhms", -1_179_811.0))
        assertEquals("1352 d 17:39:24", text("dtdhms", 116_876_364.0))
    }

    @Test
    fun `the parts of a clock have units`() {
        assertEquals("999ms", text("clockms", 999.0, 0))
        assertEquals("59s:999ms", text("clockms", 59_999.0))
        assertEquals("59s", text("clockms", 59_999.0, 0))
        assertEquals("59m:59s:999ms", text("clockms", 3_599_999.0))
        assertEquals("59m", text("clockms", 3_599_999.0, 0))
        assertEquals("59m:59s", text("clockms", 3_599_999.0, 1))
        assertEquals("1h", text("clockms", 7_199_999.0, 0))
        assertEquals("1h:59m:59s", text("clockms", 7_199_999.0, 2))
        assertEquals("100h:59m:59s:999ms", text("clockms", 363_599_999.0))
        assertEquals("100h:59m", text("clocks", 363_599.999, 1))
    }

    private fun text(
        unit: String,
        value: Double,
        decimals: Int? = null,
    ) = unitFormatOf(unit, ENGLISH_UTC).format(value, decimals).asText()
}
