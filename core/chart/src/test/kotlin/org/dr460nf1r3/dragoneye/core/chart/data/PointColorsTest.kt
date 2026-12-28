package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Display
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The colour of a point by the value mappings of a field. The cases are ported from
 * public/app/plugins/panel/xychart/fieldValueColors.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class PointColorsTest {
    private val thresholds =
        FieldOptions(
            color = FieldColor("thresholds", null),
            thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"))),
        )

    @Test
    fun `a value without a mapping is grey, also if the field has thresholds`() {
        val mappings = listOf("1" shownAs "green", "2" shownAs "yellow", "3" shownAs "red")

        assertEquals(
            listOf(Severity.OK, Severity.WARNING, Severity.CRITICAL, Severity.NEUTRAL),
            colorsOf(mappings, listOf(1.0, 2.0, 3.0, 4.0)),
        )
    }

    @Test
    fun `the first mapping with a colour counts`() {
        val mappings = listOf("1" shownAs null, 0.0..10.0 shownAs "red", 0.0..Double.MAX_VALUE shownAs "green")

        assertEquals(
            listOf(Severity.CRITICAL, Severity.OK, Severity.NEUTRAL),
            colorsOf(mappings, listOf(1.0, 11.0, -1.0)),
        )
    }

    @Test
    fun `a mapping can give a missing value a colour`() {
        val mappings = listOf(Special(Special.Match.NULL_OR_NAN, Display(text = null, color = "red")))

        assertEquals(
            listOf(Severity.CRITICAL, Severity.CRITICAL, Severity.NEUTRAL),
            colorsOf(mappings, listOf(null, Double.NaN, 1.0)),
        )
    }

    @Test
    fun `mappings that only have a text leave the colour to the field`() {
        assertEquals(listOf(Severity.OK, Severity.OK), colorsOf(listOf("1" shownAs null), listOf(1.0, 2.0)))
    }

    private infix fun String.shownAs(color: String?) = ValueMapping.Exact(this, Display(text = "Text", color = color))

    private infix fun ClosedRange<Double>.shownAs(color: String) =
        ValueMapping.Range(from = start, to = endInclusive, display = Display(text = null, color = color))

    private fun colorsOf(
        mappings: List<ValueMapping>,
        values: List<Double?>,
    ): List<Severity?> {
        val content = XyChartContent(NO_LEGEND, series = listOf(Series(color = Matcher.ByName("state"))))
        val override = FieldRules.Override(Matcher.ByName("state"), thresholds.copy(mappings = mappings))
        val places = Numbers(values.indices.map { it.toDouble() })
        val frame = frameOf(columnOf("x", places), columnOf("y", places), columnOf("state", Numbers(values)))
        val fields = fieldsOf(frame, panel = panelOf(content, overrides = listOf(override)))
        val points = checkNotNull(xyChartOf(fields, content, ENGLISH_UTC)).series.single().points
        return points.map { (it.color as? ChartColor.Meaning)?.severity }
    }
}
