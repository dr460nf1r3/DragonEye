package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

private val PERCENT_RANGE = Bounds(min = 0.0, max = 100.0)

/**
 * Some cases are ported from packages/grafana-data/src/field/displayProcessor.test.ts and
 * packages/grafana-data/src/field/scale.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class FieldDisplayTest {
    private val options =
        FieldOptions(
            unit = "percent",
            thresholds =
                Thresholds(
                    Thresholds.Mode.ABSOLUTE,
                    listOf(Thresholds.Step(null, "green"), Thresholds.Step(90.0, "red")),
                ),
            mappings = listOf(ValueMapping.Exact("100", ValueMapping.Display(text = "Full", color = "blue"))),
        )

    @Test
    fun `has the unit and the severity of the threshold`() {
        assertShows("42%", Severity.OK, show(CellValue.Number(42.0)))
        assertShows("95%", Severity.CRITICAL, show(CellValue.Number(95.0)))
    }

    @Test
    fun `a mapping wins over the threshold`() {
        assertShows("Full", Severity.INFO, show(CellValue.Number(100.0)))
    }

    @Test
    fun `a mapping without a text keeps the number`() {
        val colored = options.copy(mappings = listOf(ValueMapping.Exact("5", ValueMapping.Display(null, "red"))))

        assertShows("5%", Severity.CRITICAL, show(CellValue.Number(5.0), colored))
    }

    @Test
    fun `a missing value has the text of the dashboard`() {
        assertShows("", null, show(CellValue.Missing))
        assertShows("Nothing", null, show(CellValue.Missing, options.copy(noValue = "Nothing")))
    }

    @Test
    fun `another colour mode does not use the thresholds`() {
        val fixed = options.copy(color = FieldColor(mode = "fixed", fixed = "blue"))

        assertEquals(null, show(CellValue.Number(95.0), fixed).severity)
    }

    @Test
    fun `shows other types`() {
        assertEquals("ready", show(CellValue.Text("ready")).text)
        assertEquals("true", show(CellValue.Flag(true)).text)
        assertEquals("1%, a", show(CellValue.Several(listOf(CellValue.Number(1.0), CellValue.Text("a")))).text)
        assertEquals("1970-01-01 00:00:01", show(CellValue.Time(1000)).text)
    }

    @Test
    fun `a flag has its own meaning if the colour is not one of the value`() {
        val palette = options.copy(color = FieldColor(mode = "palette-classic", fixed = null))

        assertEquals(Severity.OK, show(CellValue.Flag(true), palette).severity)
        assertEquals(Severity.CRITICAL, show(CellValue.Flag(false), palette).severity)
        assertEquals(null, show(CellValue.Text("ready"), palette).severity)
    }

    @Test
    fun `a text is only a number if the field has a unit`() {
        val plain = FieldOptions()

        assertEquals("22.1122334455", show(CellValue.Text("22.1122334455"), plain).text)
        assertEquals("2882377905688543293", show(CellValue.Text("2882377905688543293"), plain).text)
        assertEquals("1.0 kW", show(CellValue.Text("1000"), FieldOptions(unit = "watt", decimals = 1)).text)
        assertEquals("N/A", show(CellValue.Text("N/A"), FieldOptions(unit = "watt")).text)
        assertEquals("nothing", show(CellValue.Text(""), FieldOptions(noValue = "nothing")).text)
    }

    @Test
    fun `an axis tick has no zeros at the end`() {
        assertEquals("60 ms", tick(0.06, FieldOptions(unit = "s"), 2))
        assertEquals("1.2", tick(1.2, FieldOptions(), 2))
        assertEquals("13.5", tick(13.50008, FieldOptions(), 3))
        assertEquals("$1.20", tick(1.2, FieldOptions(unit = "currencyUSD"), 2))
        assertEquals("True", tick(1.0, FieldOptions(unit = "bool"), 2))
        assertEquals("1.200", tick(1.2, FieldOptions(decimals = 3), 1))
        assertEquals("1 minute", tick(60.0, FieldOptions(unit = "dtdurations"), 0))
    }

    @Test
    fun `the share is the place in the range`() {
        assertEquals(0.42, show(CellValue.Number(42.0)).share, 1e-9)
        assertEquals(0.0, show(CellValue.Number(Double.NaN)).share, 0.0)
    }

    @Test
    fun `a time can have milliseconds or a unit`() {
        val display =
            FieldDisplay(options = FieldOptions(), range = PERCENT_RANGE, region = ENGLISH_UTC, hasMilliseconds = true)

        assertEquals("1970-01-01 00:00:01.005", display.show(CellValue.Time(1005)).text)
        assertEquals("1970", show(CellValue.Time(1005), FieldOptions(unit = "time:YYYY")).text)
        assertEquals("NaN", show(CellValue.Number(Double.NaN)).text)
    }

    @Test
    fun `a value has the share and the step of the scale`() {
        val steps =
            listOf(null to "green", 50.0 to "yellow", 75.0 to "red").map { Thresholds.Step(it.first, it.second) }
        val shown = show(CellValue.Number(70.0), FieldOptions(thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, steps)))

        assertEquals(0.7, shown.share, 1e-9)
        assertEquals(Severity.WARNING, shown.severity)
    }

    private fun tick(
        value: Double,
        fieldOptions: FieldOptions,
        decimals: Int,
    ) = FieldDisplay(fieldOptions, PERCENT_RANGE, ENGLISH_UTC).show(CellValue.Number(value), decimals).text

    private fun assertShows(
        text: String,
        severity: Severity?,
        actual: DisplayText,
    ) = assertEquals(text to severity, actual.text to actual.severity)

    private fun show(
        cell: CellValue,
        fieldOptions: FieldOptions = options,
    ) = FieldDisplay(fieldOptions, PERCENT_RANGE, ENGLISH_UTC).show(cell)
}
