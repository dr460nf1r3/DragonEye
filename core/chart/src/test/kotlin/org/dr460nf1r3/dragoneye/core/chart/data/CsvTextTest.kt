package org.dr460nf1r3.dragoneye.core.chart.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvTextTest {
    @Test
    fun `a value with a separator, a quote or a line break is in quotes`() {
        assertEquals(
            "a,\"b,c\",\"say \"\"hi\"\"\",\"two\nlines\"\r\n",
            csvLine(listOf("a", "b,c", "say \"hi\"", "two\nlines")),
        )
        assertEquals("\"a;b\",\" padded \",\r\n", csvLine(listOf("a;b", " padded ", "")))
    }

    @Test
    fun `a text cannot run as a formula`() {
        val formulas = listOf("=1+1", "+cmd", "-2+3", "@SUM(A1)", "\t=1", "\r=1", "\n=1", "＝1+1", "-", "-∞", "-1 °C")

        assertEquals(
            listOf(
                "'=1+1",
                "'+cmd",
                "'-2+3",
                "'@SUM(A1)",
                "\"'\t=1\"",
                "\"'\r=1\"",
                "\"'\n=1\"",
                "'＝1+1",
                "'-",
                "'-∞",
                "'-1 °C",
            ),
            formulas.map { csvLine(listOf(it)).removeSuffix("\r\n") },
        )
    }

    @Test
    fun `a number keeps its sign`() {
        val numbers = listOf("-4.5", "-0.1", "+49", "1e-7", "-1.5e+21")

        assertEquals(numbers.joinToString(",") + "\r\n", csvLine(numbers))
    }
}
