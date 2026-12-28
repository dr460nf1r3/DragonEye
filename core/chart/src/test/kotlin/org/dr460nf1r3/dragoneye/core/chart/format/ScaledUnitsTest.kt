package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The units with a prefix for the size. The cases are ported from
 * packages/grafana-data/src/valueFormats/symbolFormatters.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ScaledUnitsTest {
    @Test
    fun `a decimal unit goes below its base`() {
        val values = listOf(0.0, 1e-12, 1e-9, 1e-6, 0.001, 0.999, 1.0, 999.0, 1000.0, 1e6, 1e9, 1e15, -1e9, -999.0)

        assertEquals(
            listOf(
                "0 V",
                "1 pV",
                "1 nV",
                "1 µV",
                "1 mV",
                "999 mV",
                "1 V",
                "999 V",
                "1 kV",
                "1 MV",
                "1 GV",
                "1 PV",
                "-1 GV",
                "-999 V",
            ),
            values.map { decimalUnit("V").format(it, null).asText() },
        )
    }

    @Test
    fun `the sign is before the currency`() {
        val values = listOf(0.0, 999.0, 1000.0, 1e12, 1e15, -1e9, -999.0)

        assertEquals(
            listOf("@0", "@999", "@1K", "@1T", "@1000T", "-@1B", "-@999"),
            values.map { currency("@").format(it, null).asText() },
        )
        assertEquals(
            listOf("0@", "999@", "1K@", "1T@", "1000T@", "-1B@", "-999@"),
            values.map { currency("@", isSuffix = true).format(it, null).asText() },
        )
    }

    @Test
    fun `a binary unit has no smaller one`() {
        assertEquals("0.5 B", binaryUnit("B").format(0.5, 1).asText())
        assertEquals("1 KiB", binaryUnit("B").format(1024.0, null).asText())
        assertEquals("512 B", binaryUnit("B", offset = 1).format(0.5, null).asText())
        assertEquals("1024 YiB", binaryUnit("B").format(Math.pow(1024.0, 9.0), null).asText())
    }
}
