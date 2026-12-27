package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Display
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special.Match
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The texts that replace a value. Some cases are ported from packages/grafana-data/src/field/displayProcessor.test.ts
 * of Grafana 13.4.0 (Apache-2.0).
 */
class ValueMappingTest {
    private val mappings =
        listOf(
            ValueMapping.Exact("0", display("Down")),
            ValueMapping.Exact("idle", display("Waiting")),
            ValueMapping.Range(from = 2.0, to = null, display = display("Many")),
            ValueMapping.Range(from = null, to = -1.0, display = display("Negative")),
            ValueMapping.Pattern("/^err(.*)/", display("Error$1")),
            ValueMapping.Special(Match.NULL_OR_NAN, display("Unknown")),
            ValueMapping.Special(Match.TRUE, display("Yes")),
            ValueMapping.Special(Match.EMPTY, display("Blank")),
        )

    @Test
    fun `replaces numbers`() {
        assertEquals("Down", textOf(CellValue.Number(0.0)))
        assertEquals("Down", textOf(CellValue.Number(-0.0)))
        assertEquals("Many", textOf(CellValue.Number(2.0)))
        assertEquals("Many", textOf(CellValue.Number(Double.POSITIVE_INFINITY)))
        assertEquals("Negative", textOf(CellValue.Number(-7.5)))
        assertNull(textOf(CellValue.Number(1.0)))
    }

    @Test
    fun `replaces texts`() {
        assertEquals("Waiting", textOf(CellValue.Text("idle")))
        assertEquals("Error 42", textOf(CellValue.Text("err 42")))
        assertEquals("Blank", textOf(CellValue.Text("")))
        assertEquals("Many", textOf(CellValue.Text("12 ms")))
        assertEquals("Yes", textOf(CellValue.Text("true")))
        assertNull(textOf(CellValue.Text("busy")))
    }

    @Test
    fun `replaces special values`() {
        assertEquals("Unknown", textOf(CellValue.Missing))
        assertEquals("Unknown", textOf(CellValue.Number(Double.NaN)))
        assertEquals("Yes", textOf(CellValue.Flag(true)))
        assertNull(textOf(CellValue.Flag(false)))
    }

    @Test
    fun `the first match wins`() {
        val two =
            listOf(
                ValueMapping.Exact("5", display("first")),
                ValueMapping.Range(from = 0.0, to = 9.0, display = display("second")),
            )

        assertEquals("first", two.displayOf(CellValue.Number(5.0))?.text)
        assertEquals("second", two.displayOf(CellValue.Number(9.0))?.text)
    }

    @Test
    fun `a pattern replaces only the part that it fits`() {
        assertEquals("host.example.com", patternText(pattern = "/node/", text = "host", value = "node.example.com"))
        assertEquals(
            "hostname",
            patternText(pattern = "([^.]*).example.com", text = "$1", value = "hostname.example.com"),
        )
        assertEquals("", patternText(pattern = "([^.]*).example.com", text = "", value = "hostname.example.com"))
        assertNull(patternText(pattern = "([^.]*).example.com", text = "$1", value = "hostname.acme.com"))
    }

    @Test
    fun `the key is the shortest text of the number`() {
        val mapping = listOf(ValueMapping.Exact("1.0", display("never")), ValueMapping.Exact("1.5", display("half")))

        assertNull(mapping.displayOf(CellValue.Number(1.0)))
        assertEquals("half", mapping.displayOf(CellValue.Number(1.5))?.text)
        assertEquals("then", listOf(ValueMapping.Exact("5", display("then"))).displayOf(CellValue.Time(5))?.text)
    }

    private fun patternText(
        pattern: String,
        text: String,
        value: String,
    ) = listOf(ValueMapping.Pattern(pattern, display(text))).displayOf(CellValue.Text(value))?.text

    @Test
    fun `a broken pattern matches nothing`() {
        val broken = listOf(ValueMapping.Pattern("/(/", display("never")))

        assertNull(broken.displayOf(CellValue.Text("(")))
    }

    private fun textOf(cell: CellValue) = mappings.displayOf(cell)?.text

    private fun display(text: String) = Display(text = text, color = null)
}
