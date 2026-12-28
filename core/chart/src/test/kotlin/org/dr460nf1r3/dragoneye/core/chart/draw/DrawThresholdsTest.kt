package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.math.MEDIUM_AXIS
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Step
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private val AREA = Rect(left = 0f, top = 0f, right = 200f, bottom = 100f)
private val WINDOW = 0L..100L
private val STEPS = listOf(Step(null, "green"), Step(50.0, "red"))

/**
 * The value 0 is at the bottom and the maximum at the top of a plot with a height of 100. The cases are ported from
 * packages/grafana-ui/src/components/uPlot/config/UPlotThresholds.test.ts of Grafana 13.4.0 (Apache-2.0). In the app a
 * line always has dashes, and a chart never has its time axis on the side.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawThresholdsTest {
    private val colors = ChartColors(lightColorScheme())

    @Test
    fun `a line goes over the whole width at the value of the step`() {
        val shapes = draw(ThresholdStyle.LINE)
        val line = shapes.lines.single()

        assertEquals(Offset(x = 0f, y = 50f) to Offset(x = 200f, y = 50f), line.start to line.end)
        assertEquals(colors.colorOf(Severity.CRITICAL), line.color)
        assertEquals(emptyList<Rect>(), shapes.rects)
    }

    @Test
    fun `the lowest step has no line`() {
        assertEquals(emptyList<Any>(), draw(ThresholdStyle.LINE, steps = STEPS.take(1)).lines)
    }

    @Test
    fun `an area goes from its step to the next one`() {
        val shapes = draw(ThresholdStyle.AREA)

        assertEquals(listOf(AREA.copy(top = 50f), AREA.copy(bottom = 50f)), shapes.rects)
        assertEquals(emptyList<Any>(), shapes.lines)
    }

    @Test
    fun `a panel can have lines and areas or none of them`() {
        assertEquals(1 to 2, draw(ThresholdStyle.LINE_AND_AREA).run { lines.size to rects.size })
        assertEquals(0 to 0, draw(ThresholdStyle.OFF).run { lines.size to rects.size })
    }

    @Test
    fun `a percentage is a part of the axis`() {
        val steps = listOf(Step(0.0, "green"), Step(50.0, "yellow"), Step(80.0, "red"))

        val lines = draw(style = ThresholdStyle.LINE, mode = Mode.PERCENTAGE, steps = steps, max = 200.0).lines
        assertEquals(listOf(50f, 20f), lines.map { it.start.y }.filter { it < AREA.bottom })
    }

    @Test
    fun `a transparent step has the colour of the step before it`() {
        val steps = listOf(Step(null, "green"), Step(30.0, "transparent"), Step(70.0, "red"))

        assertEquals(
            listOf(Severity.OK, Severity.CRITICAL).map(colors::colorOf),
            draw(ThresholdStyle.LINE, steps = steps).lines.map { it.color },
        )
        assertEquals(2, draw(ThresholdStyle.AREA, steps = steps).rects.size)
    }

    private fun draw(
        style: ThresholdStyle,
        mode: Mode = Mode.ABSOLUTE,
        steps: List<Step> = STEPS,
        max: Double = 100.0,
    ): DrawnShapes {
        val options =
            FieldOptions(
                min = 0.0,
                max = max,
                thresholds = Thresholds(mode, steps),
                graph = GraphStyle(thresholds = style),
            )
        val fields = fieldsOf(seriesOf("a", listOf(10.0, 20.0)), panel = panelOf(options = options))
        val axes =
            timeSeriesModel(fields, WINDOW).axes.map { axis ->
                AxisLayout(
                    axis = axis,
                    values = axis.valueAxis(WINDOW, MEDIUM_AXIS),
                    ticks = emptyList(),
                    title = null,
                    isRight = false,
                    thresholdDash = plotText().thresholdDash(),
                )
            }
        val layout =
            PlotLayout(frame = PlotFrame(AREA, WINDOW), axes = axes, timeLabels = emptyList(), shapes = emptyList())
        return DrawnShapes.drawn(AREA.size) { drawThresholds(layout, colors) }
    }
}
