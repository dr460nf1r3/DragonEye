package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.MEDIUM_AXIS
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Points
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Transform
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val WINDOW = 0L..100L
private val SIZE = AxisLength(length = 140.0, minimumDistance = 30.0)

class TimeSeriesModelTest {
    @Test
    fun `needs a time column and draws booleans as numbers`() {
        val flags =
            seriesOf("a", listOf(1.0, 2.0)).let { frame ->
                frame.copy(fields = frame.fields.take(1) + columnOf("up", Column.Booleans(listOf(true, false))))
            }
        val texts = flags.copy(fields = flags.fields.take(1) + columnOf("t", Column.Texts(listOf("a", "b"))))
        val timeless = flags.copy(fields = listOf(columnOf("n", Column.Numbers(listOf(1.0, 2.0)))))

        assertEquals(
            listOf(1.0, 0.0),
            modelOf(flags)
                .series
                .single()
                .samples
                .map { it.value },
        )
        assertTrue(modelOf(texts, timeless).series.isEmpty())
    }

    @Test
    fun `samples are in the order of time`() {
        val frame = seriesOf("a", listOf(1.0, 2.0, 3.0))
        val times = columnOf("Time", Column.Times(listOf(20, null, 10)))

        val samples = modelOf(frame.copy(fields = listOf(times, frame.fields.last()))).series.single().samples

        assertEquals(listOf(10L to 3.0, 20L to 1.0), samples.map { it.time to it.value })
    }

    @Test
    fun `series with the same unit share an axis`() {
        val frames = arrayOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(2.0)), seriesOf("c", listOf(900.0)))
        val override = FieldRules.Override(FieldRules.Matcher.ByName("c"), FieldOptions(unit = "ms"))
        val fields = fieldsOf(*frames, panel = panelOf(overrides = listOf(override)))
        val axes = timeSeriesModel(fields, WINDOW).axes

        assertEquals(listOf(listOf("a", "b"), listOf("c")), axes.map { axis -> axis.series.map { it.field.name } })
        assertEquals("1 s", axes.last().labels(axes.last().valueAxis(WINDOW, SIZE)).let { it[it.lastIndex - 1] })
    }

    @Test
    fun `only the values in the window change the axis`() {
        val axis = modelOf(seriesOf("a", listOf(10.0, 20.0, 9000.0), step = 40)).axes.single()

        assertEquals(
            21.0,
            axis.boundsIn(0L..50L).max,
            0.0,
        )
        assertEquals(
            9900.0,
            axis.boundsIn(WINDOW).max,
            0.0,
        )
    }

    @Test
    fun `stacked series are on top of each other`() {
        val options = FieldOptions(graph = GraphStyle(stacking = Stacking(Stacking.Mode.NORMAL, "A")))
        val model = modelOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(2.0)), options = options)

        assertEquals(
            Extent(base = 1.0, top = 3.0),
            model.series
                .last()
                .extents
                .single()
                .value,
        )
        assertEquals(
            2.0,
            model.series
                .last()
                .samples
                .single()
                .value,
        )
    }

    @Test
    fun `percent stacking has an axis in percent`() {
        val stacking = GraphStyle(stacking = Stacking(Stacking.Mode.PERCENT, "A"))
        val options = FieldOptions(unit = "ms", graph = stacking)
        val axis = modelOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(3.0)), options = options).axes.single()
        val valueAxis = axis.valueAxis(WINDOW, SIZE)

        assertEquals(listOf("0%", "25%", "50%", "75%", "100%"), axis.labels(valueAxis))
    }

    @Test
    fun `percent stacking keeps the limits of the dashboard`() {
        val graph = GraphStyle(stacking = Stacking(Stacking.Mode.PERCENT, "A"))
        val limited = listOf(FieldOptions(min = -0.5, graph = graph), FieldOptions(max = 2.0, graph = graph))

        val bounds = limited.map { modelOf(seriesOf("a", listOf(1.0)), options = it).axes.single().boundsIn(WINDOW) }
        assertEquals(listOf(Bounds(min = -0.5, max = 1.0), Bounds(min = 0.0, max = 2.0)), bounds)
    }

    @Test
    fun `tick labels have the decimals that the step needs`() {
        val axis = modelOf(seriesOf("a", listOf(1.1, 1.3))).axes.single()

        assertEquals(listOf("1.1", "1.2", "1.3"), axis.labels(axis.valueAxis(WINDOW, SIZE)))
    }

    @Test
    fun `thresholds are values of the axis`() {
        val style = GraphStyle(thresholds = ThresholdStyle.LINE)
        val steps = Thresholds(Mode.PERCENTAGE, listOf(Step(null, "green"), Step(50.0, "red")))
        val options = FieldOptions(min = 0.0, max = 40.0, graph = style, thresholds = steps)
        val axis = modelOf(seriesOf("a", listOf(1.0)), options = options).axes.single()

        assertEquals(listOf(null, 20.0), axis.thresholds(axis.valueAxis(WINDOW, SIZE)).map { it.start })
        assertNull(axisWithout(options).thresholds(axis.valueAxis(WINDOW, SIZE)).firstOrNull())
    }

    @Test
    fun `a logarithmic axis starts at a positive value`() {
        val options =
            FieldOptions(graph = GraphStyle(axis = Axis(scale = GraphStyle.Axis.Scale.Logarithmic(base = 10))))
        val axis = modelOf(seriesOf("a", listOf(0.0, 3.0, 4000.0)), options = options).axes.single()

        assertEquals(
            1.0,
            axis.boundsIn(WINDOW).min,
            0.0,
        )
    }

    @Test
    fun `shows the time of the data if the period is not known`() {
        assertEquals(0L..20L, modelOf(seriesOf("a", listOf(1.0, 2.0, 3.0)), window = null).window)
        assertEquals(-1_800_000L..1_800_000L, modelOf(seriesOf("a", listOf(1.0)), window = null).window)
    }

    @Test
    fun `an axis can be logarithmic on both sides of zero`() {
        val scale = Axis.Scale.SymmetricLogarithmic(base = 10, linearThreshold = 1.0)
        val options = FieldOptions(unit = "s", graph = GraphStyle(axis = Axis(scale = scale)))
        val axis = modelOf(seriesOf("a", listOf(-90.0, 0.0, 4000.0)), options = options).axes.single()

        assertEquals(Bounds(min = -100.0, max = 10_000.0), axis.boundsIn(WINDOW))
        val large = axis.valueAxis(WINDOW, AxisLength(length = 400.0, minimumDistance = 15.0))
        assertTrue(axis.labels(large).toString(), "0 s" in axis.labels(large) && "10 s" in axis.labels(large))
    }

    @Test
    fun `an axis can have zero in its middle`() {
        val options = FieldOptions(graph = GraphStyle(axis = Axis(hasCenteredZero = true)))

        val axis = modelOf(seriesOf("a", listOf(3.0, 4.0)), options = options).axes.single()

        assertEquals(Bounds(min = -4.8, max = 4.8), axis.boundsIn(WINDOW))
    }

    @Test
    fun `a negative series goes down but keeps its value`() {
        val options =
            FieldOptions(
                graph =
                    GraphStyle(transform = Transform.NEGATIVE_Y, stacking = Stacking(Stacking.Mode.NORMAL, "A")),
            )
        val model = modelOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(2.0)), options = options)

        val last = model.series.last()
        assertEquals(Extent(base = -1.0, top = -3.0), last.extents.single().value)
        assertEquals(2.0, last.samples.single().value)
    }

    @Test
    fun `a constant series has its first value in the whole window`() {
        val options = FieldOptions(graph = GraphStyle(transform = Transform.CONSTANT))

        val series = modelOf(seriesOf("a", listOf(null, 5.0, 9.0)), options = options).series.single()

        val line = listOf(0L to Extent(base = 0.0, top = 5.0), 100L to Extent(base = 0.0, top = 5.0))
        assertEquals(line, series.extents.map { it.time to it.value })
        assertEquals(Points.NEVER, series.style.points)
        val empty = modelOf(seriesOf("a", listOf(null)), options = options).series.single()
        assertEquals(emptyList<Double>(), empty.extents.mapNotNull { it.value })
    }

    @Test
    fun `the dashboard chooses the longest step of a line`() {
        val options = FieldOptions(graph = GraphStyle(longestStepMilliseconds = 15))

        val samples = modelOf(seriesOf("a", listOf(1.0, 2.0), step = 40), options = options).series.single().extents

        assertEquals(listOf(0L, 15, 40, 55), samples.map { it.time })
        assertEquals(listOf(true, false, true, false), samples.map { it.value != null })
    }

    @Test
    fun `a hidden series has no line and no place on an axis`() {
        val hide = FieldRules.Override(FieldRules.Matcher.ByName("b"), hidden(FieldVisibility(isHidden = true)))
        val panel = panelOf(overrides = listOf(hide))
        val frames = arrayOf(seriesOf("a", listOf(1.0)), seriesOf("b", listOf(900.0)))

        val model = timeSeriesModel(fieldsOf(*frames, panel = panel), WINDOW)

        assertEquals(listOf("a"), model.series.map { it.field.name })
    }

    @Test
    fun `a series can be absent from the legend or from the values at the cursor`() {
        val legend = modelOf(seriesOf("a", listOf(1.0)), options = hidden(FieldVisibility(isHiddenInLegend = true)))
        val tooltip = modelOf(seriesOf("a", listOf(1.0)), options = hidden(FieldVisibility(isHiddenInTooltip = true)))

        assertEquals(listOf(0, 1), listOf(legend, tooltip).map { legendItems(it.series, emptyList()).size })
        assertEquals(listOf(1, 0), listOf(legend, tooltip).map { it.cursorSeries().size })
    }

    @Test
    fun `a count and a percentage do not have the unit of the series`() {
        val calculations = listOf(Standard.MAX, Standard.COUNT, Standard.DIFFERENCE_PERCENT, Calculation.Percentile(50))
        val model = modelOf(seriesOf("a", listOf(1.0, 2.0, 4.0)), options = FieldOptions(unit = "s"))

        val item = legendItems(model.series, calculations).single()

        assertEquals(listOf("4 s", "3", "300%", "2 s"), item.values.values.toList())
    }

    @Test
    fun `an axis of bytes has its ticks at powers of two`() {
        val values = listOf(0.0, 7.5 * 1024 * 1024)
        val labels =
            listOf("bytes", "decbytes").map { unit ->
                val axis = modelOf(seriesOf("a", values), options = FieldOptions(unit = unit)).axes.single()
                axis.labels(axis.valueAxis(WINDOW, MEDIUM_AXIS))
            }

        assertEquals(listOf("0 B", "2 MiB", "4 MiB", "6 MiB", "8 MiB"), labels.first())
        assertEquals(listOf("0 B", "2 MB", "4 MB", "6 MB", "8 MB"), labels.last())
    }

    private fun hidden(visibility: FieldVisibility) = FieldOptions(visibility = visibility)

    private fun axisWithout(options: FieldOptions): ChartAxis =
        modelOf(seriesOf("a", listOf(1.0)), options = options.copy(graph = null)).axes.single()

    private fun modelOf(
        vararg frames: Frame,
        options: FieldOptions = FieldOptions(),
        window: LongRange? = WINDOW,
    ) = timeSeriesModel(fieldsOf(*frames, panel = panelOf(options = options)), window)

    private fun ChartAxis.boundsIn(window: LongRange) = valueAxis(window, SIZE).run { scale.bounds }
}
