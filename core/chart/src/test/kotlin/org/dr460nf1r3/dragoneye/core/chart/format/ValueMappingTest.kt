package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Display
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special.Match
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The texts that replace a value. Some cases are ported from packages/grafana-data/src/field/displayProcessor.test.ts
 * and packages/grafana-data/src/utils/valueMappings.test.ts of Grafana 13.4.0 (Apache-2.0).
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
        assertNull(textOf(CellValue.Text("\u0663")))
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
        assertEquals("$\u0663", patternText(pattern = "/.*/", text = "$\u0663", value = "host"))
        assertEquals("", patternText(pattern = "([^.]*).example.com", text = "", value = "hostname.example.com"))
        assertNull(patternText(pattern = "([^.]*).example.com", text = "$1", value = "hostname.acme.com"))
        assertEquals("[a]-[b]", patternText(pattern = "/\\w/g", text = "[$&]", value = "a-b"))
        assertEquals("up", patternText(pattern = "/^(?<state>\\w+)(?=:).*/", text = "$<state>", value = "up: 3"))
    }

    @Test
    fun `the key is the shortest text of the number`() {
        val mapping = listOf(ValueMapping.Exact("1.0", display("never")), ValueMapping.Exact("1.5", display("half")))

        assertNull(mapping.displayOf(CellValue.Number(1.0)))
        assertEquals("half", mapping.displayOf(CellValue.Number(1.5))?.text)
        assertEquals("then", listOf(ValueMapping.Exact("5", display("then"))).displayOf(CellValue.Time(5))?.text)
    }

    @Test
    fun `the first of the ranges that overlap wins`() {
        val ranges =
            listOf(
                ValueMapping.Exact("11", display("elva")),
                ValueMapping.Exact("Infinity", display("wow infinity!")),
                ValueMapping.Exact("-Infinity", display("wow negative infinity!")),
                ValueMapping.Range(from = 1.0, to = 9.0, display = display("1-9")),
                ValueMapping.Range(from = 8.0, to = 12.0, display = display("8-12")),
            )
        val expected =
            mapOf(
                CellValue.Text("100") to null,
                CellValue.Text("11") to "elva",
                CellValue.Number(11.0) to "elva",
                CellValue.Number(Double.POSITIVE_INFINITY) to "wow infinity!",
                CellValue.Number(Double.NEGATIVE_INFINITY) to "wow negative infinity!",
                CellValue.Text("9") to "1-9",
                CellValue.Text("12") to "8-12",
            )

        assertEquals(expected, expected.mapValues { (cell, _) -> ranges.displayOf(cell)?.text })
    }

    @Test
    fun `a missing value and one that is not a number are different`() {
        val special =
            listOf(
                ValueMapping.Special(Match.NULL, display("it is null")),
                ValueMapping.Special(Match.NAN, display("it is nan")),
            )

        assertEquals("it is null", special.displayOf(CellValue.Missing)?.text)
        assertEquals("it is nan", special.displayOf(CellValue.Number(Double.NaN))?.text)
        assertNull(special.displayOf(CellValue.Number(42.0)))
        assertNull(special.displayOf(CellValue.Text("foo")))
    }

    @Test
    fun `a text that only looks like a number has to be equal`() {
        val texts = listOf("2/0/12", "20whatever", "2:0", "192.168.1.1", "9.9")
        val mapping = texts.map { ValueMapping.Exact(it, display("mapped $it")) }
        val others = listOf("2/1/12", "2:1", "20whateve", "20", "00020.4", "192", "192.168", "192.168.1")

        assertEquals(texts.map { "mapped $it" }, texts.map { mapping.displayOf(CellValue.Text(it))?.text })
        assertEquals(others.map { null }, others.map { mapping.displayOf(CellValue.Text(it)) })
        assertEquals("mapped 9.9", mapping.displayOf(CellValue.Number(9.9))?.text)
    }

    @Test
    fun `the first pattern that fits wins, and one without a text only gives a colour`() {
        val patterns =
            listOf(
                ValueMapping.Pattern("^([^.]*).foo.com$", display("Hostname $1")),
                ValueMapping.Pattern("^([^.]*).bar.com$", display("Hostname $1")),
                ValueMapping.Pattern("/hello/", Display(text = null, color = "red")),
            )

        assertEquals("Hostname www", patterns.displayOf(CellValue.Text("www.foo.com"))?.text)
        assertEquals("Hostname ftp", patterns.displayOf(CellValue.Text("ftp.bar.com"))?.text)
        assertNull(patterns.displayOf(CellValue.Text("www.baz.com")))
        assertEquals(Display(text = null, color = "red"), patterns.displayOf(CellValue.Text("hello my name is")))
        assertEquals("one line", patternText(pattern = "/.*/s", text = "one line", value = "hello \n my name is"))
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
