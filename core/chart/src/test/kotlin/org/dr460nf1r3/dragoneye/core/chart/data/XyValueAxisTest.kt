package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.junit.Assert.assertEquals
import org.junit.Test

private val LOGARITHMIC = Axis(scale = Axis.Scale.Logarithmic(10))

/** The vertical axes of an XY chart with the fields a and b, and which values have a place on them. */
class XyValueAxisTest {
    @Test
    fun `two fields without a unit share one axis, also if only one of them has a limit`() {
        val axes = axesOf(FieldOptions(min = 0.0), FieldOptions())

        assertEquals(listOf(0.0 to null), axes.map { it.min to it.max })
    }

    @Test
    fun `the limits of a shared axis are the widest ones`() {
        val axes = axesOf(FieldOptions(min = 5.0, max = 50.0), FieldOptions(min = -5.0, max = 20.0))

        assertEquals(listOf(-5.0 to 50.0), axes.map { it.min to it.max })
    }

    @Test
    fun `the first field decides the scale, and the first title counts`() {
        val axes = axesOf(optionsOf(LOGARITHMIC), optionsOf(Axis(softMin = 1.0, label = "Load")))

        assertEquals(listOf(LOGARITHMIC), axes.map { it.style })
        assertEquals(listOf(AxisName("Load", isOwn = false)), axes.map { it.title })
    }

    @Test
    fun `fields with other units have an axis each`() {
        val axes = axesOf(FieldOptions(unit = "short"), FieldOptions(unit = "bytes", max = 9.0))

        assertEquals(listOf("short" to null, "bytes" to 9.0), axes.map { it.unit to it.max })
    }

    @Test
    fun `a logarithmic axis has no place for zero and for a negative number`() {
        val options = optionsOf(LOGARITHMIC)

        assertEquals(listOf(5.0), chartOf(options, FieldOptions()).valuesOf("a"))
        assertEquals(listOf(5.0), chartOf(options, FieldOptions()).valuesOf("b"))
        assertEquals(listOf(-1.0, 0.0, 5.0), chartOf(FieldOptions(), options).valuesOf("a"))
        val x = chartOf(FieldOptions(), FieldOptions(), x = options)
        assertEquals(listOf(0.0, 5.0), x.valuesOf("a"))
    }

    private fun XyChart.valuesOf(name: String) = series.single { it.series.name == name }.points.map { it.value }

    private fun axesOf(vararg values: FieldOptions): List<AxisKey> =
        chartOf(*values).series.map { it.line.axis }.distinct()

    private fun optionsOf(axis: Axis) = FieldOptions(graph = GraphStyle(axis = axis))

    private fun chartOf(
        vararg values: FieldOptions,
        x: FieldOptions = FieldOptions(),
    ): XyChart {
        val content = XyChartContent(NO_LEGEND)
        val numbers = Numbers(listOf(-1.0, 0.0, 5.0))
        val names = listOf("a", "b")
        val columns = names.map { columnOf(it, numbers) }
        val frame = frameOf(columnOf("x", Numbers(listOf(0.0, 1.0, 10.0))), *columns.toTypedArray())
        val overrides =
            (names.zip(values) + ("x" to x)).map { (name, options) ->
                FieldRules.Override(Matcher.ByName(name), options)
            }
        val fields = fieldsOf(frame, panel = panelOf(content, overrides = overrides))
        return checkNotNull(xyChartOf(fields, content, ENGLISH_UTC))
    }
}
