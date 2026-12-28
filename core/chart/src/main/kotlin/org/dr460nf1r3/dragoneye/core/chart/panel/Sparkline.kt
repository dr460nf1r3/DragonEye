package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.windowOf
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.addCurve
import org.dr460nf1r3.dragoneye.core.chart.draw.topLine
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLimits
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.downsample
import org.dr460nf1r3.dragoneye.core.chart.math.linearAxis
import org.dr460nf1r3.dragoneye.core.chart.math.runs
import org.dr460nf1r3.dragoneye.core.chart.math.withMissingSamples
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Interpolation
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private const val AREA_ALPHA = 0.2f
private val LINE_WIDTH = 2.dp

/** The course of a value without axes. */
@Composable
internal fun Sparkline(
    samples: StableList<TimedValue<Double>>,
    window: LongRange?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val inset = with(LocalDensity.current) { LINE_WIDTH.toPx() }
    val stroke = remember(inset) { Stroke(width = inset, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    BoxWithConstraints(modifier) {
        val size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
        val shape =
            rememberCalculated(samples, window, size, inset) {
                lineAndArea(samples = samples, window = window, size = size, inset = inset)
            }
        Canvas(Modifier.fillMaxSize()) {
            shape?.let { (line, area) ->
                drawPath(area, color, alpha = AREA_ALPHA)
                drawPath(line, color, style = stroke)
            }
        }
    }
}

private fun lineAndArea(
    samples: List<TimedValue<Double>>,
    window: LongRange?,
    size: Size,
    inset: Float,
): Pair<Path, Path> {
    val line = Path()
    val area = Path()
    val frame =
        PlotFrame(
            area = Rect(left = 0f, top = inset, right = size.width, bottom = size.height),
            window = windowOf(window, samples.map { it.time }),
        )
    val values = samples.asSequence().mapNotNull { it.value }
    val scale = linearAxis(values, AxisLimits(), AxisLength(length = 1.0, minimumDistance = 1.0)).scale
    samples.lines(frame).forEach { run ->
        val points = run.topLine(frame, scale)
        line.addCurve(points, Interpolation.LINEAR)
        area.addCurve(points, Interpolation.LINEAR)
        area.lineTo(x = frame.xOf(run.last().time), y = size.height)
        area.lineTo(x = frame.xOf(run.first().time), y = size.height)
        area.close()
    }
    return line to area
}

private fun List<TimedValue<Double>>.lines(frame: PlotFrame): List<List<PlotPoint>> =
    withMissingSamples()
        .map { (time, value) -> TimedValue(time, value?.let { Extent(base = 0.0, top = it) }) }
        .runs(Gaps.Open)
        .map { it.downsample(frame.window, frame.area.width.toInt()) }
        .filter { it.isNotEmpty() }
