package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle.Marks
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/**
 * The tests of the size are ported from public/app/plugins/panel/xychart/scatter.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class XyChartTest {
    private val bySize = Series(size = Matcher.ByName("size"))
    private val byColor = Series(color = Matcher.ByName("noise"))

    @Test
    fun `without a field, each point has the size and the colour of its series`() {
        val chart = chartOf(rows(), options = FieldOptions(points = PointStyle(diameter = 7.0)))

        assertDiameters(listOf(7.0, 7.0, 7.0), chart)
        assertEquals(
            List(3) { ChartColor.Slot(0) },
            chart.series
                .single()
                .points
                .map { it.color },
        )
        assertDiameters(listOf(5.0, 5.0, 5.0), chartOf(rows()))
    }

    @Test
    fun `the area of a point shows its value`() {
        val limits = FieldOptions(points = PointStyle(smallest = 2.0, largest = 10.0))
        val chart = chartOf(rows("size" to listOf(0.0, 50.0, 100.0)), series = bySize, options = limits)

        assertDiameters(listOf(2.0, sqrt(52.0), 10.0), chart)
        assertDiameters(
            listOf(5.0, sqrt(5012.5), 100.0),
            chartOf(rows("size" to listOf(0.0, 50.0, 100.0)), series = bySize),
        )
    }

    @Test
    fun `the sizes of all series have the same scale`() {
        val limits = FieldOptions(points = PointStyle(smallest = 2.0, largest = 10.0))
        val frames = arrayOf(rows("size" to listOf(0.0, 50.0, null)), rows("size" to listOf(50.0, 100.0, 75.0)))
        val chart = chartOf(*frames, series = bySize, options = limits)

        assertArrayEquals(doubleArrayOf(2.0, sqrt(52.0), 2.0), chart.series[0].diameters(), 1e-9)
        assertArrayEquals(doubleArrayOf(sqrt(52.0), 10.0, sqrt(76.0)), chart.series[1].diameters(), 1e-9)
    }

    @Test
    fun `equal values give the fixed size`() {
        val style = FieldOptions(points = PointStyle(diameter = 12.0, smallest = 1.0, largest = 10.0))
        val chart = chartOf(rows("size" to listOf(5.0, 5.0, 5.0)), series = bySize, options = style)

        assertDiameters(listOf(12.0, 12.0, 12.0), chart)
    }

    @Test
    fun `thresholds give each point the meaning of its value`() {
        val steps = listOf(Thresholds.Step(null, "green"), Thresholds.Step(50.0, "red"))
        val options =
            FieldOptions(
                color = FieldColor("thresholds", null),
                thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, steps),
            )
        val chart = chartOf(rows("noise" to listOf(10.0, 90.0, null)), series = byColor, options = options)

        val points = chart.series.single()
        val colors = points.points.map { it.color }
        assertEquals(listOf(ChartColor.Meaning(Severity.OK), ChartColor.Meaning(Severity.CRITICAL)), colors.take(2))
        assertEquals(points.series.ownColor, colors.last())
        assertEquals(ChartColor.Meaning(Severity.CRITICAL), points.markColor)
    }

    @Test
    fun `a ramp goes from the lowest to the highest value of its field in all series`() {
        val options = FieldOptions(color = FieldColor("continuous-BlPu", null))
        val frames = arrayOf(rows("noise" to listOf(100.0, 150.0, 150.0)), rows("noise" to listOf(200.0, 300.0, 300.0)))
        val chart = chartOf(*frames, series = byColor, options = options)

        assertEquals(listOf(0.0, 0.25, 0.25), chart.series[0].shares())
        assertEquals(listOf(0.5, 1.0, 1.0), chart.series[1].shares())
        val limited = chartOf(*frames, series = byColor, options = options.copy(min = 0.0, max = 400.0))
        assertEquals(listOf(0.25, 0.375, 0.375), limited.series[0].shares())
    }

    @Test
    fun `a row without a number on one of the axes is no point`() {
        val chart =
            chartOf(
                frameOf(
                    columnOf("x", Numbers(listOf(null, 1.0, 2.0, 3.0, 4.0))),
                    columnOf("y", Numbers(listOf(1.0, null, Double.NaN, 30.0, 40.0))),
                ),
            )

        assertEquals(
            listOf(3 to 30.0, 4 to 40.0),
            chart.series
                .single()
                .points
                .map { it.row to it.value },
        )
        assertEquals(2, chart.total)
        assertEquals(
            listOf("3" to "4", "30" to "40"),
            chart.series
                .single()
                .extents
                .map { it.ends },
        )
        assertNull(xyChartOf(fieldsOf(frameOf(timesOf(2))), XyChartContent(NO_LEGEND), ENGLISH_UTC))
    }

    @Test
    fun `the axis has space on both sides of the numbers`() {
        val axis = chartOf(rows()).axis
        val length = axis.window.last - axis.window.first

        assertTrue(checkNotNull(axis.placeOf(1.0)) > axis.window.first + length / 25)
        assertTrue(checkNotNull(axis.placeOf(3.0)) < axis.window.last - length / 25)
        assertEquals(AxisName("x", isOwn = true), axis.title)
        assertNull(chartOf(rows(), options = axisOf(Axis(placement = Axis.Placement.HIDDEN))).axis.title)
        assertEquals(
            AxisName("Load", isOwn = false),
            chartOf(rows(), options = axisOf(Axis(label = "Load"))).axis.title,
        )
    }

    @Test
    fun `an axis of times ends at the first and the last time`() {
        val times = timesOf(3, step = 60_000)
        val series = Series(x = Matcher.ByName("Time"))
        val chart = chartOf(frameOf(times, columnOf("y", Numbers(listOf(1.0, 2.0, 3.0)))), series = series)

        assertEquals(0L..120_000L, chart.axis.window)
        assertEquals(
            listOf(0L, 60_000L, 120_000L),
            chart.series
                .single()
                .points
                .map { it.place },
        )
        val single = chartOf(frameOf(timesOf(1), columnOf("y", Numbers(listOf(1.0)))), series = series)
        assertEquals(-60_000L..60_000L, single.axis.window)
    }

    @Test
    fun `a logarithmic axis has no place for zero`() {
        val data =
            frameOf(columnOf("x", Numbers(listOf(0.0, 1.0, 10.0))), columnOf("y", Numbers(listOf(1.0, 2.0, 3.0))))

        val chart = chartOf(data, options = axisOf(Axis(scale = Axis.Scale.Logarithmic(10))))
        assertEquals(
            listOf(2.0, 3.0),
            chart.series
                .single()
                .points
                .map { it.value },
        )
    }

    @Test
    fun `too many points are drawn in part, and the chart knows their number`() {
        val numbers = Numbers(List(50_001) { it.toDouble() })
        val chart = chartOf(frameOf(columnOf("x", numbers), columnOf("y", numbers)))

        assertEquals(50_001, chart.total)
        assertEquals(16_667, chart.ordered.size)
        assertEquals(
            listOf(0, 3, 6),
            chart.series
                .single()
                .points
                .take(3)
                .map { it.row },
        )
        assertEquals(
            "50000",
            chart.series
                .single()
                .extents
                .last()
                .ends
                ?.second,
        )
    }

    @Test
    fun `the points have an order from left to right, and a part of the axis has a part of them`() {
        val data =
            frameOf(
                columnOf("x", Numbers(listOf(30.0, 10.0, 20.0, 20.0))),
                columnOf("y", Numbers(listOf(1.0, 2.0, 3.0, 4.0))),
            )
        val chart = chartOf(data)
        val places = chart.ordered.map { (_, point) -> point.place }

        assertEquals(listOf(1, 2, 3, 0), chart.ordered.map { (_, point) -> point.row })
        assertEquals(0L..3L, chart.pointsIn(chart.axis.window))
        assertEquals(1L..2L, chart.pointsIn(places[1]..places[1]))
        assertTrue(chart.pointsIn(places[0] + 1 until places[1]).isEmpty())
    }

    @Test
    fun `the options say whether a series has points, a line or both`() {
        fun styleOf(marks: Marks?) =
            chartOf(rows(), options = FieldOptions(points = PointStyle(marks = marks)))
                .series
                .single()
                .style
                .run { hasPoints to lineWidth }

        assertEquals(
            listOf(true to 0, true to 0, false to 2, true to 2),
            listOf(null, Marks.POINTS, Marks.LINES, Marks.POINTS_AND_LINES).map(::styleOf),
        )
    }

    private fun rows(vararg others: Pair<String, List<Double?>>): Frame =
        frameOf(
            columnOf("x", Numbers(listOf(1.0, 2.0, 3.0))),
            columnOf("y", Numbers(listOf(10.0, 20.0, 30.0))),
            *others.map { (name, values) -> columnOf(name, Numbers(values)) }.toTypedArray(),
        )

    private fun axisOf(axis: Axis) = FieldOptions(graph = GraphStyle(axis = axis))

    // The options are those of the field x, of the size and of the colour, and the points of y have them too.
    private fun chartOf(
        vararg frames: Frame,
        series: Series = Series(),
        options: FieldOptions = FieldOptions(),
    ): XyChart {
        val content = XyChartContent(NO_LEGEND, series = listOf(series))
        val overrides = listOf(FieldRules.Override(Matcher.ByName("y"), FieldOptions(points = options.points)))
        val others = FieldRules.Override(Matcher.ByNames(setOf("y"), isExcluding = true), options)
        val fields = fieldsOf(*frames, panel = panelOf(content, overrides = overrides + others))
        return checkNotNull(xyChartOf(fields, content, ENGLISH_UTC))
    }

    private fun XyPoints.diameters() = points.map { it.diameter }.toDoubleArray()

    private fun XyPoints.shares() = points.map { (it.color as ChartColor.Ramp).share }

    private fun assertDiameters(
        expected: List<Double>,
        chart: XyChart,
    ) {
        assertArrayEquals(expected.toDoubleArray(), chart.series.single().diameters(), 1e-9)
    }
}
