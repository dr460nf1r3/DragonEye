package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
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
        val options = FieldOptions(graph = GraphStyle(axis = Axis(logarithmBase = 10)))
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

    private fun axisWithout(options: FieldOptions): ChartAxis =
        modelOf(seriesOf("a", listOf(1.0)), options = options.copy(graph = null)).axes.single()

    private fun modelOf(
        vararg frames: Frame,
        options: FieldOptions = FieldOptions(),
        window: LongRange? = WINDOW,
    ) = timeSeriesModel(fieldsOf(*frames, panel = panelOf(options = options)), window)

    private fun ChartAxis.boundsIn(window: LongRange) = valueAxis(window, SIZE).run { scale.bounds }
}
