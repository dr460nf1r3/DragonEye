package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The digits of a number. The cases are ported from packages/grafana-data/src/valueFormats/valueFormats.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class NumberTextTest {
    @Test
    fun `chooses the decimals`() {
        val values = listOf(100.0, 100.4, 100.5, 27.4, 27.5, -100.0, -100.5, -100.6, -27.5, -27.6, 0.0)

        assertEquals(
            listOf("100", "100", "101", "27.4", "27.5", "-100", "-100", "-101", "-27.5", "-27.6", "0"),
            values.map { toFixed(it, null) },
        )
    }

    @Test
    fun `keeps the decimals of the dashboard`() {
        assertEquals("100.0", toFixed(100.0, 1))
        assertEquals("100.4", toFixed(100.37, 1))
        assertEquals("100.40", toFixed(100.4, 2))
        assertEquals("0.00", toFixed(0.0, 2))
        assertEquals("186", toFixed(186.123, -2))
        assertEquals("0." + "0".repeat(100), toFixed(0.0, 101))
        assertEquals("1.5" + "0".repeat(20), toFixed(1.5, 21))
    }

    @Test
    fun `huge and tiny numbers have an exponent`() {
        assertEquals("1e-101", toFixed(1e-101, null))
        assertEquals("-1e-101", toFixed(-1e-101, null))
        assertEquals("1.7976931348623157e+308", toFixed(Double.MAX_VALUE, null))
        assertEquals("2.2250738585072014e-308", toFixed(2.2250738585072014e-308, null))
        assertEquals("100000000000000000000", numberText(1e20))
        assertEquals("1e+21", numberText(1e21))
        assertEquals("0.000001", numberText(1e-6))
        assertEquals("1e-7", numberText(1e-7))
    }

    @Test
    fun `a large odd number stays the same`() {
        assertEquals("4503599627370497", toFixed(4_503_599_627_370_497.0, 0))
    }
}
