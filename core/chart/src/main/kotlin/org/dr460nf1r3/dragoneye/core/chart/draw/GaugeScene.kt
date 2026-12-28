package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val FULL_CIRCLE = 360f
private const val LABEL_CHARACTERS = "000 MiB"
private const val MARK_SHARE = 0.4f
private const val GLOW_ALPHA = 0.7f
private const val CAP_STEPS = 4
private const val CAP_STEP = 5f
private val LARGEST_MARK = 8.dp
private val RANGE_WIDTH = 4.dp
private val RANGE_GAP = 3.dp

/** All of a [gauge] that does not depend on its value. */
internal class GaugeScene(
    val gauge: GaugeArc,
    size: Size,
    private val text: PlotText,
    private val colors: ChartColors,
) {
    private val outer =
        gaugeFrame(
            size = size,
            isCircle = gauge.isCircle,
            margin = if (gauge.hasLabels) text.lineHeight else 0f,
            side = if (gauge.hasLabels) text.widthOf(LABEL_CHARACTERS) else 0f,
        )
    private val rangeSpace = if (gauge.hasRanges) text.pixels(RANGE_WIDTH + RANGE_GAP) else 0f

    val width: Float = outer.barWidth(gauge.bar.widthFactor)
    val frame: GaugeFrame = outer.copy(radius = (outer.radius - rangeSpace - width / 2).coerceAtLeast(1f))
    val track: Brush = SolidColor(colors.track)
    val color: Brush = SolidColor(colors.colorOf(gauge.color))
    val markColor: Color = colors.textOn(colors.colorOf(gauge.color))
    val markRadius: Float = minOf(a = width / 2 * MARK_SHARE, b = text.pixels(LARGEST_MARK))

    /** A light around the origin. */
    val glow: Brush =
        colors.colorOf(gauge.color).let { color ->
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = GLOW_ALPHA), Color.Transparent),
                center = Offset.Zero,
                radius = width,
            )
        }

    /** The parts of the bar in the colours that they have when the value has passed them. */
    val segments: List<GaugePart> = if (gauge.bar.segments > 1) segmentsOf() else emptyList()
    val stroke: Stroke =
        Stroke(width, cap = if (segments.isEmpty() && gauge.bar.isRounded) StrokeCap.Round else StrokeCap.Butt)

    val rangeFrame: GaugeFrame = outer.copy(radius = outer.radius - text.pixels(RANGE_WIDTH) / 2)
    val rangeStroke = Stroke(text.pixels(RANGE_WIDTH))
    val ranges: List<GaugePart> = if (gauge.hasRanges) rangesOf() else emptyList()
    val labels: List<Pair<Offset, TextLayoutResult>> = if (gauge.hasLabels) labelsOf() else emptyList()

    private val gradients = if (gauge.bar.hasGradient) List(CAP_STEPS + 1) { gradientAfter(it * CAP_STEP) } else null

    /**
     * The angle before the start of the bar where its gradient begins, because a round end is there. A bar that is
     * almost a full circle has less space for it.
     */
    fun capAngle(end: Float): Float {
        val space = (FULL_CIRCLE - frame.sweep * end) / 2
        return (space / CAP_STEP).toInt().coerceIn(0..CAP_STEPS) * CAP_STEP
    }

    fun gradient(
        end: Float,
        capAngle: Float,
    ): Brush? = gradients?.run { get((capAngle / CAP_STEP).toInt()).brushAt(end) }

    private fun gradientAfter(space: Float) =
        PassedBrushes(gauge.ranges, gauge.color, colors) { shown, places ->
            ShaderBrush(
                SweepGradientShader(frame.center, shown, places.map { (space + it * frame.sweep) / FULL_CIRCLE }),
            )
        }

    private fun segmentsOf(): List<GaugePart> {
        val inner = (frame.radius - width / 2) / text.pixels(1.dp)
        return frame.segments(gauge.bar.segments, gauge.bar.segmentSpacing, innerRadius = inner).map { (start, end) ->
            GaugePart(start, end, SolidColor(colors.colorAt(start, gauge.ranges, gauge.color)))
        }
    }

    private fun rangesOf(): List<GaugePart> {
        val gap = text.pixels(RANGE_GAP) / rangeFrame.radius / Math.toRadians(outer.sweep.toDouble()).toFloat() / 2
        return gauge.ranges.map { range ->
            val start = if (range.start > 0) range.start + gap else 0f
            val end = if (range.end < 1) range.end - gap else 1f
            GaugePart(start, maxOf(a = start, b = end), SolidColor(colors.colorOf(range.severity)))
        }
    }

    // A label grows away from the arc, so it never covers it.
    private fun labelsOf(): List<Pair<Offset, TextLayoutResult>> =
        gauge.ranges.filter { it.label != null }.map { range ->
            val label = text.measure(range.label.orEmpty())
            val point = outer.pointAt(share = range.start, distance = outer.radius + text.pixels(RANGE_GAP))
            val direction = outer.pointAt(range.start, distance = 1f) - outer.center
            val left = point.x - label.size.width * (1 - direction.x) / 2
            val top = point.y - label.size.height * (1 - direction.y) / 2
            Offset(x = left, y = top) to label
        }
}
