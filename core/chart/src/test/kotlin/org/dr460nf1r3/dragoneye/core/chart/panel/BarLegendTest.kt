package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/plugins/panel/barchart/BarChartLegend.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
class BarLegendTest {
    private val steps =
        FieldOptions(
            color = FieldColor("thresholds", null),
            thresholds =
                Thresholds(
                    Thresholds.Mode.ABSOLUTE,
                    listOf(Thresholds.Step(null, "green"), Thresholds.Step(15.0, "red")),
                ),
        )

    @Test
    fun `has each field with its calculations`() {
        val content = BARS.copy(legend = BARS.legend.copy(calculations = listOf(Standard.SUM)))

        assertEquals(
            listOf("sold" to listOf("33"), "returned" to listOf("3")),
            items(content).map { it.name to it.values.values.toList() },
        )
    }

    @Test
    fun `does not have a field that the dashboard hides there`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHiddenInLegend = true))

        assertEquals(
            listOf("returned"),
            items(overrides = listOf(FieldRules.Override(Matcher.ByName("sold"), hidden))).map { it.name },
        )
    }

    @Test
    fun `has the steps of the thresholds if they give the bars their colours`() {
        assertEquals(listOf("sold", "returned", "< 15", "15+"), items(options = steps).map { it.name })
        assertEquals(2, items(BARS.copy(legend = BARS.legend.copy(isTable = true)), options = steps).size)
        assertEquals(2, items(BARS.copy(colorField = "sold"), options = steps).size)
    }

    @Test
    fun `a mark is neutral until a category is selected, if its bars have different states`() {
        val model = modelOf(options = steps)

        assertEquals(
            listOf(ChartColor.Several, ChartColor.Meaning(Severity.OK)),
            model.legendItems(BARS.legend, ENGLISH_UTC).take(2).map { it.color },
        )
        val rows = model.cursorRows()
        assertEquals(
            listOf(ChartColor.Several, ChartColor.Meaning(Severity.OK)),
            rows.map { it.valueAt(null).mark?.color },
        )
        assertEquals(
            listOf(ChartColor.Meaning(Severity.CRITICAL), ChartColor.Meaning(Severity.OK)),
            rows.map { it.valueAt(model.places.placeOf(1)).mark?.color },
        )
    }

    @Test
    fun `a colour that does not depend on the value stays`() {
        assertEquals(
            listOf(ChartColor.Slot(0), ChartColor.Slot(1)),
            modelOf().cursorRows().map { it.valueAt(null).mark?.color },
        )
    }

    private fun items(
        content: BarChartContent = BARS,
        options: FieldOptions = FieldOptions(),
        overrides: List<FieldRules.Override> = emptyList(),
    ): List<LegendItem> = modelOf(content, options, overrides).legendItems(content.legend, ENGLISH_UTC)

    private fun modelOf(
        content: BarChartContent = BARS,
        options: FieldOptions = FieldOptions(color = FieldColor("palette-classic", null)),
        overrides: List<FieldRules.Override> = emptyList(),
    ): BarChartModel {
        val columns =
            listOf(
                columnOf("product", Column.Texts(listOf("apple", "pear"))),
                columnOf("sold", Column.Numbers(listOf(14.0, 19.0))),
                columnOf("returned", Column.Numbers(listOf(2.0, 1.0))),
            )
        val fields =
            fieldsOf(Frame(refId = "A", name = null, fields = columns), panel = panelOf(content, options, overrides))
        return (barChart(fields, content, ENGLISH_UTC) as BarChartResult.Ready).model
    }
}
