package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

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

    private fun colorWith(
        color: FieldColor?,
        thresholds: Thresholds? = null,
    ): ChartColor {
        val panel = panelOf(options = FieldOptions(color = color, thresholds = thresholds))
        val fields = fieldsOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(1.0, 20.0, null)), panel = panel)
        return timeSeriesModel(fields, window = null).series.last().color
    }
}
