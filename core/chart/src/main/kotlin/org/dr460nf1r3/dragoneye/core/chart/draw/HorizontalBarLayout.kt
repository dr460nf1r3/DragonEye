package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.ValueAxis
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val QUARTER_TURN = 90f
private const val LONGEST_NAME_SHARE = 0.35f
private const val TRIES = 3
private val GAP = 6.dp
private val TICK_DISTANCE = 30.dp

/** The names and the axes of bars that go to the right. Only the first axis has labels, which are below the bars. */
internal class HorizontalBarLayout(
    model: BarChartModel,
    private val width: Float,
    private val text: PlotText,
) {
    private val categoryTitle = model.names.title
    private val nameWidth =
        if (model.names.isHidden) {
            0f
        } else {
            minOf(a = text.widestOf(model.names.longest), b = width * LONGEST_NAME_SHARE)
        }
    val nameLeft: Float = if (categoryTitle == null) 0f else text.lineHeight + text.pixels(GAP)
    private val left = nameLeft + if (model.names.isHidden) 0f else nameWidth + text.pixels(GAP)
    private val length: Float
    private val labels: List<Pair<Double, TextLayoutResult>>
    private val title: TextLayoutResult?

    /** The axes without labels, because they are drawn after a turn. */
    val axes: List<AxisLayout>
    val axisHeight: Float

    /** The space below the rows, where the lines of the thresholds have their shapes. */
    val markHeight: Dp get() = axes.maxOfOrNull { it.thresholdMark } ?: 0.dp

    init {
        val shown = model.axes.firstOrNull { !it.isHidden }
        val space = maxOf(a = width - left, b = 1f)
        length = maxOf(a = space - (shown?.lastLabelWidth(space) ?: 0f) / 2, b = 1f)
        val values = model.axes.associateWith { it.fittingAxis(length) }
        labels = if (shown == null) emptyList() else labelsOf(shown, values.getValue(shown))
        title = shown?.run { key.title }?.let { text.measure(it.text, maxWidth = length) }
        axisHeight = listOfNotNull(labels.firstOrNull(), title).size * (text.lineHeight + text.pixels(GAP))
        axes =
            values.map { (axis, layout) ->
                AxisLayout(
                    axis = axis,
                    values = layout,
                    ticks = if (axis === shown) labels else emptyList(),
                    title = null,
                    isRight = false,
                    thresholdDash = text.thresholdDash(),
                )
            }
    }

    fun rowArea(height: Float): Rect = Rect(left = left, top = 0f, right = left + length, bottom = height)

    /** Long names are often only different at their end. Null if the axis is hidden. */
    fun nameOf(name: String): TextLayoutResult? =
        if (nameWidth > 0) text.measure(name, maxWidth = nameWidth, overflow = TextOverflow.MiddleEllipsis) else null

    /** The plot of a chart with an upright axis, which is drawn after a quarter turn. */
    fun turnedPlot(height: Float): PlotLayout =
        PlotLayout(
            frame = PlotFrame(Rect(left = 0f, top = 0f, right = height, bottom = length), window = 0L..1L),
            axes = axes,
            timeLabels = emptyList(),
            shapes = emptyList(),
        )

    /** The title of the categories next to rows with the [height]. */
    fun categoryTitle(height: Float): TextLayoutResult? = categoryTitle?.let { text.measure(it, maxWidth = height) }

    /** The grid and the thresholds of the [plot]. */
    fun drawBehind(
        scope: DrawScope,
        plot: PlotLayout,
        colors: ChartColors,
    ) {
        with(scope) {
            withTransform({
                translate(left = left + length)
                rotate(QUARTER_TURN, pivot = Offset.Zero)
            }) {
                drawGrid(plot, colors)
                drawThresholds(plot, colors, turn = -QUARTER_TURN)
            }
        }
    }

    fun drawAxis(
        scope: DrawScope,
        colors: ChartColors,
    ) {
        with(scope) {
            val scale = (axes.firstOrNull { it.ticks.isNotEmpty() } ?: return).values.scale
            val top = GAP.toPx()
            labels.forEach { (value, label) ->
                val middle = left + scale.fraction(value).toFloat() * length
                val start = (middle - label.size.width / 2).coerceAtMost(width - label.size.width).coerceAtLeast(0f)
                drawText(label, colors.quietText, Offset(x = start, y = top))
            }
            if (title != null) {
                val start = left + (length - title.size.width) / 2
                drawText(title, colors.quietText, Offset(x = start, y = 2 * top + text.lineHeight))
            }
        }
    }

    private fun labelsOf(
        axis: ChartAxis,
        values: ValueAxis,
    ) = values.ticks.zip(axis.labels(values).map(text::measure))

    // The width of a label depends on the distance of the ticks, so a wider label needs another try.
    private fun ChartAxis.fittingAxis(length: Float): ValueAxis {
        var distance = text.pixels(TICK_DISTANCE)
        repeat(TRIES) {
            val axis = axisWith(distance, length)
            val widest = text.widestOf(labels(axis)) + text.pixels(GAP) * 2
            if (widest <= distance) return axis
            distance = widest
        }
        return axisWith(distance, length)
    }

    // The middle of the last label is at its tick, which can be at the end of the bars.
    private fun ChartAxis.lastLabelWidth(length: Float): Float =
        labels(fittingAxis(length)).lastOrNull()?.let(text::widthOf) ?: 0f

    private fun ChartAxis.axisWith(
        distance: Float,
        length: Float,
    ) = valueAxis(0L..0L, AxisLength(length = length.toDouble(), minimumDistance = distance.toDouble()))
}
