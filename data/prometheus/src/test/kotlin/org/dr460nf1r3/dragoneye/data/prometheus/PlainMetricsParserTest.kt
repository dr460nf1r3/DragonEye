package org.dr460nf1r3.dragoneye.data.prometheus

import org.junit.Assert.assertEquals
import org.junit.Test

class PlainMetricsParserTest {
    @Test
    fun `reads the values without labels, comments and other metrics`() {
        val text =
            """
            # HELP size Bytes.
            size 1.25e+07 1798359405
            size_total 3
            other 4
            series 8
            bad
            """.trimIndent()

        val values = PlainMetricsParser.parse(text, setOf("size", "series", "bad"))

        assertEquals(mapOf("size" to 12_500_000.0, "series" to 8.0), values)
    }
}
