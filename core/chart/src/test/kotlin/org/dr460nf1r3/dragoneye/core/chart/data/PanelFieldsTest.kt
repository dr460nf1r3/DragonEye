package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/** Some cases are ported from packages/grafana-data/src/field/fieldOverrides.test.ts of Grafana 13.4.0 (Apache-2.0). */
class PanelFieldsTest {
    private val gauge =
        PanelContent.Gauge(
            reduce = reduceWith(),
            orientation = Orientation.AUTO,
            hasThresholdMarkers = true,
            hasThresholdLabels = false,
        )

    @Test
    fun `all fields share the range of all numbers`() {
        val fields = fieldsOf(seriesOf("low", listOf(-2.0, 5.0)), seriesOf("high", listOf(null, Double.NaN, 40.0)))

        assertEquals(List(4) { Bounds(min = -2.0, max = 40.0) }, fields.map { it.range })
    }

    @Test
    fun `the dashboard can set one end of the range`() {
        val fields = fieldsOf(seriesOf("a", listOf(3.0, 5.0)), panel = panelOf(options = FieldOptions(min = 0.0)))

        assertEquals(Bounds(min = 0.0, max = 5.0), fields.last().range)
    }

    @Test
    fun `a single value has a range around it`() {
        assertEquals(Bounds(min = 9.0, max = 11.0), fieldsOf(seriesOf("a", listOf(10.0))).last().range)
        assertEquals(Bounds(min = -11.0, max = -9.0), fieldsOf(seriesOf("a", listOf(-10.0))).last().range)
        assertEquals(Bounds(min = 0.0, max = 100.0), fieldsOf(seriesOf("a", listOf(0.0))).last().range)
        assertEquals(Bounds(min = 0.0, max = 100.0), fieldsOf(seriesOf("a", emptyList())).last().range)
    }

    @Test
    fun `a gauge of percent goes to the full percentage`() {
        val percent = panelOf(gauge, FieldOptions(unit = "percent"))
        val share = panelOf(gauge, FieldOptions(unit = "percentunit", min = 0.5))

        assertEquals(
            Bounds(min = 0.0, max = 100.0),
            fieldsOf(seriesOf("a", listOf(20.0)), panel = percent).last().range,
        )
        assertEquals(Bounds(min = 0.5, max = 1.0), fieldsOf(seriesOf("a", listOf(0.7)), panel = share).last().range)
    }

    @Test(timeout = 5_000)
    fun `does not run an expression that is refused`() {
        val slow = "/(x+x+)+y/"
        val mappings = listOf(slow, "/x/").map { ValueMapping.Pattern(it, ValueMapping.Display(it, null)) }
        val override = FieldRules.Override(FieldRules.Matcher.ByRegexp(slow), FieldOptions(unit = "ms"))
        val panel = panelOf(options = FieldOptions(mappings = mappings), overrides = listOf(override))
        val data = dataOf(*Array(100) { seriesOf("x".repeat(100), listOf(1.0)) })

        val fields =
            panelFields(panel, data.copy(refusedRegexes = listOf(RefusedRegex(slow, isSlow = true))), ENGLISH_UTC)

        assertEquals(listOf(mappings.drop(1) to null), fields.map { it.options.mappings to it.options.unit }.distinct())
    }

    @Test
    fun `an override changes only the fields that fit`() {
        val override = FieldRules.Override(FieldRules.Matcher.ByName("b"), FieldOptions(unit = "ms", displayName = "B"))
        val fields =
            fieldsOf(
                seriesOf("a", listOf(1.0)),
                seriesOf("b", listOf(1.0)),
                panel = panelOf(overrides = listOf(override)),
            )

        assertEquals(listOf("a", "B"), fields.filter { it.name != "Time" }.map { it.name })
        assertEquals(
            "1 ms",
            fields
                .last()
                .display
                .show(CellValue.Number(1.0))
                .text,
        )
    }

    @Test
    fun `a series has the colour that the mode gives it`() {
        val thresholds = Thresholds(Mode.ABSOLUTE, listOf(Step(null, "green"), Step(10.0, "red")))

        assertEquals(ChartColor.Slot(1), colorWith(null))
        assertEquals(ChartColor.Slot(1), colorWith(FieldColor("palette-classic", null)))
        assertEquals(ChartColor.Hue(0.0), colorWith(FieldColor(mode = "fixed", fixed = "dark-red")))
        assertEquals(
            ChartColor.Meaning(Severity.CRITICAL),
            colorWith(FieldColor("thresholds", null), thresholds),
        )
    }

    @Test
    fun `finds the lowest and the highest number of all fields`() {
        val table =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        columnOf("title", Column.Texts(listOf("AAA", "200", "true"))),
                        columnOf("value", Column.Numbers(listOf(100.0, -20.0, 200.0))),
                        columnOf("value2", Column.Numbers(listOf(1234.0, null, 1000.0))),
                    ),
            )

        assertEquals(Bounds(min = -20.0, max = 1234.0), fieldsOf(table).last().range)
        assertEquals(
            Bounds(min = 0.0, max = 2.0),
            fieldsOf(seriesOf("a", listOf(1.0, 2.0)), seriesOf("b", listOf(0.0, 0.0))).last().range,
        )
    }

    @Test
    fun `a field can have the range of its own values`() {
        val name = FieldRules.Matcher.ByName("second")
        val panel = panelOf(overrides = listOf(FieldRules.Override(name, FieldOptions(hasOwnRange = true))))
        val table =
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        columnOf("first", Column.Numbers(listOf(-1.0, -2.0))),
                        columnOf("second", Column.Numbers(listOf(1.0, null, 2.0))),
                        columnOf("third", Column.Numbers(listOf(1000.0, 2000.0))),
                    ),
            )
        val all = Bounds(min = -2.0, max = 2000.0)

        assertEquals(listOf(all, Bounds(min = 1.0, max = 2.0), all), fieldsOf(table, panel = panel).map { it.range })
    }

    @Test
    fun `keeps the range of the dashboard`() {
        val panel = panelOf(options = FieldOptions(min = -20.0, max = 0.0))

        assertEquals(
            Bounds(min = -20.0, max = 0.0),
            fieldsOf(seriesOf("a", listOf(5.0, 70.0)), panel = panel).last().range,
        )
    }

    @Test
    fun `an override wins over the defaults, and the last override wins`() {
        val overrides =
            listOf("ms", "bytes").map { unit ->
                FieldRules.Override(FieldRules.Matcher.ByName("a"), FieldOptions(unit = unit))
            }
        val panel = panelOf(options = FieldOptions(unit = "percent", decimals = 1), overrides = overrides)

        val options = fieldsOf(seriesOf("a", listOf(1.0)), panel = panel).last().options
        assertEquals("bytes" to 1, options.unit to options.decimals)
    }

    private fun colorWith(
        color: FieldColor?,
        thresholds: Thresholds? = null,
    ): ChartColor {
        val panel = panelOf(options = FieldOptions(color = color, thresholds = thresholds))
        val fields = fieldsOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(1.0, 20.0, null)), panel = panel)
        return timeSeriesModel(fields, window = null).series.last().color
    }
}
