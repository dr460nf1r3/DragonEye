package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher.ByName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The first three tests are ported from public/app/plugins/panel/trend/utils.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class TrendDataTest {
    private val x = columnOf("x", Numbers(listOf(1.0, 2.0, 3.0)))
    private val y = columnOf("y", Numbers(listOf(10.0, 20.0, 30.0)))

    private val sparse =
        frameOf(
            columnOf("x", Numbers(listOf(0.0, 10.0, 20.0, 40.0))),
            columnOf("y", Numbers(listOf(1.0, 2.0, 3.0, 4.0))),
        )

    @Test
    fun `more than one frame is a problem`() {
        assertEquals(TrendData.Problem.SeveralFrames, trendOf(fieldsOf(frameOf(x, y), frameOf(x, y)), null))
    }

    @Test
    fun `the field of the x axis must exist and have numbers`() {
        val texts =
            frameOf(timesOf(3), columnOf("label", Column.Texts(listOf("a", "b", "c"))))

        assertEquals(TrendData.Problem.UnknownField("nonexistent"), trendOf(fieldsOf(frameOf(x, y)), "nonexistent"))
        assertEquals(TrendData.Problem.NoNumbers, trendOf(fieldsOf(texts), null))
        assertEquals(TrendData.Problem.NoNumbers, trendOf(fieldsOf(texts), "Time"))
        assertEquals(TrendData.Problem.NoNumbers, trendOf(fieldsOf(texts), "label"))
    }

    @Test
    fun `the values of the x axis must rise`() {
        val falling = columnOf("x", Numbers(listOf(3.0, 2.0, 1.0)))
        val doubled = columnOf("x", Numbers(listOf(1.0, 1.0, 2.0)))

        assertEquals(TrendData.Problem.NotAscending, trendOf(fieldsOf(frameOf(falling, y)), null))
        assertEquals(TrendData.Problem.NotAscending, trendOf(fieldsOf(frameOf(y, falling)), "x"))
        assertEquals(TrendData.Problem.NotAscending, trendOf(fieldsOf(frameOf(doubled, y)), null))
    }

    @Test
    fun `the first field with numbers is the x axis unless the panel names another one`() {
        assertEquals("x", chartOf(frameOf(timesOf(3), x, y)).x.name)
        assertEquals("x", chartOf(frameOf(y, x), xField = "x").x.name)

        val renamed = panelOf(overrides = listOf(FieldRules.Override(ByName("x"), FieldOptions(displayName = "Speed"))))
        val chart = trendOf(fieldsOf(frameOf(y, x), panel = renamed), "Speed") as TrendData.Chart
        assertEquals("x", chart.x.field.name)
    }

    @Test
    fun `the axis goes from the first to the last number, and each value has the place of its number`() {
        val speeds = columnOf("rpm", Numbers(listOf(null, 1000.0, 2000.0, 5000.0)))
        val powers = columnOf("kW", Numbers(listOf(1.0, 5.0, Double.NaN, 75.0)))
        val chart = chartOf(frameOf(timesOf(4), speeds, powers))

        val series = chart.model.series.single()
        val numbers = series.samples.map { (place, value) -> chart.places.valueAt(place) to value }

        assertEquals("kW", series.field.name)
        assertEquals(listOf(1000.0 to 5.0, 2000.0 to Double.NaN, 5000.0 to 75.0), numbers)
        assertEquals(chart.places.window, chart.model.window)
        assertEquals(listOf(0L, 1L shl 40), series.samples.run { listOf(first().time, last().time) })
    }

    @Test
    fun `the limits of the x field are those of the axis`() {
        val limits = FieldOptions(min = 0.0, max = 10.0)
        val soft = FieldOptions(graph = GraphStyle(axis = Axis(softMin = 0.0, softMax = 2.0)))
        val centered = FieldOptions(graph = GraphStyle(axis = Axis(hasCenteredZero = true)))

        assertEquals(0.0 to 10.0, boundsWith(limits))
        assertEquals(0.0 to 3.0, boundsWith(soft))
        assertEquals(-3.0 to 3.0, boundsWith(centered))
        assertEquals(1.0 to 3.0, boundsWith(FieldOptions()))
    }

    @Test
    fun `one number still has an axis`() {
        val one = columnOf("x", Numbers(listOf(50.0)))

        assertEquals(45.0 to 55.0, chartOf(frameOf(one, y)).bounds())
        assertEquals(-1.0 to 1.0, chartOf(frameOf(columnOf("x", Numbers(listOf(0.0))), y)).bounds())
    }

    @Test
    fun `a logarithmic axis ends at powers and has no place for zero`() {
        val numbers = columnOf("x", Numbers(listOf(0.0, 2.0, 20.0, 200.0)))
        val values = columnOf("y", Numbers(listOf(1.0, 2.0, 3.0, 4.0)))
        val options = FieldOptions(graph = GraphStyle(axis = Axis(scale = Scale.Logarithmic(10))))
        val chart = chartOf(frameOf(numbers, values), options = options)

        assertEquals(1.0 to 1000.0, chart.bounds())
        val series = chart.model.series.single()
        assertEquals(listOf(2.0, 3.0, 4.0), series.samples.map { it.value })
    }

    @Test
    fun `irregular numbers have no gap, because no data source gives their distance`() {
        assertEquals(listOf(1.0, 2.0, 3.0, 4.0), chartOf(sparse).drawnValues())
    }

    @Test
    fun `the dashboard gives distances in the unit of the x axis`() {
        val longest = FieldOptions(graph = GraphStyle(longestStepMilliseconds = 10))
        val connected = FieldOptions(graph = GraphStyle(gaps = Gaps.ConnectedBelow(30)))

        assertEquals(
            listOf(1.0, 2.0, 3.0, null, 4.0),
            chartOf(sparse, options = longest).drawnValues(),
        )
        val series = chartOf(sparse, options = connected).model.series
        assertEquals(Gaps.ConnectedBelow((1L shl 40) * 30 / 40), series.single().style.gaps)
    }

    private fun chartOf(
        frame: Frame,
        xField: String? = null,
        options: FieldOptions = FieldOptions(),
    ) = trendOf(fieldsOf(frame, panel = panelOf(options = options)), xField) as TrendData.Chart

    private fun boundsWith(options: FieldOptions) = chartOf(frameOf(x, y), options = options).bounds()

    private fun TrendData.Chart.bounds() = places.bounds.min to places.bounds.max

    private fun TrendData.Chart.drawnValues(): List<Double?> =
        model.series.single().run { extents.map { it.value?.top } }
}
