package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.AxisName
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement

private val GAP = 6.dp
private val TICK_DISTANCE = 30.dp
private val SMALL_TICK_DISTANCE = 15.dp
private val SMALL_PLOT = 150.dp

/** Everything about a time series plot that depends on its size. The [strip] is the height of the event marks. */
internal data class PlotLayout(
    val frame: PlotFrame,
    val axes: List<AxisLayout>,
    val timeLabels: List<Pair<Float, TextLayoutResult>>,
    val shapes: List<SeriesShape>,
    val marks: DrawScope.() -> Unit = {},
    val strip: Float = 0f,
    val events: EventScene? = null,
)

/** Null if no axis is for the [series]. */
internal fun PlotLayout.scaleOf(series: ChartSeries?): ValueScale? =
    axes.firstOrNull { it.axis.key == series?.axis }?.run { values.scale }

internal fun plotLayout(
    model: TimeSeriesModel,
    size: Size,
    labels: PlaceLabels,
    text: PlotText,
    strip: Float = 0f,
): PlotLayout {
    val layout = axesLayout(model = model, size = size, labels = labels, text = text, strip = strip)
    return layout.copy(shapes = layout.seriesShapes(text))
}

internal fun PlotLayout.seriesShapes(text: PlotText): List<SeriesShape> =
    axes.flatMap { layout ->
        layout.axis.drawnSeries.map { series ->
            seriesShape(series = series, frame = frame, scale = layout.values.scale, text = text)
        }
    }

/** The axes without a drawing of the series, for a chart that has another one. */
internal fun axesLayout(
    model: TimeSeriesModel,
    size: Size,
    labels: PlaceLabels,
    text: PlotText,
    strip: Float = 0f,
): PlotLayout {
    val above = size.copy(height = size.height - strip)
    val axes = axisLayouts(axes = model.axes, window = model.window, height = plotHeight(above, text), text = text)
    val frame = PlotFrame(area = plotArea(axes, above, text), window = model.window)
    return axes.layoutIn(frame = frame, size = size, labels = labels, text = text).copy(strip = strip)
}

internal fun List<AxisLayout>.layoutIn(
    frame: PlotFrame,
    size: Size,
    labels: PlaceLabels,
    text: PlotText,
): PlotLayout =
    PlotLayout(
        frame = frame,
        axes = this,
        timeLabels = labels.labelsOf(frame = frame, text = text, width = size.width),
        shapes = emptyList(),
    )

/**
 * The height of a plot between its labels, which have a half line above it and [linesBelow] it. Without a line, the
 * lowest value still has its lower half there.
 */
internal fun plotHeight(
    size: Size,
    text: PlotText,
    linesBelow: Int = 1,
): Float {
    val below = if (linesBelow == 0) text.lineHeight / 2 else linesBelow * (text.lineHeight + text.pixels(GAP))
    return (size.height - text.lineHeight / 2 - below).coerceAtLeast(1f)
}

internal fun plotArea(
    axes: List<AxisLayout>,
    size: Size,
    text: PlotText,
    height: Float = plotHeight(size, text),
): Rect {
    val top = text.lineHeight / 2
    val left = axes.filter { !it.isRight }.sumOf { it.space(text).toDouble() }.toFloat()
    val right = axes.filter { it.isRight }.sumOf { it.space(text).toDouble() }.toFloat()
    return Rect(
        left = left,
        top = top,
        right = (size.width - right).coerceAtLeast(left + 1),
        bottom = top + height,
    )
}

/** The place of the title is next to the labels, on the outer side. */
internal fun AxisLayout.space(text: PlotText): Float {
    val labels = if (width > 0) width + text.pixels(GAP) else 0f
    return labels + if (title == null) 0f else text.lineHeight + text.pixels(GAP)
}

// A phone has space for one axis on each side. More axes only have the values in the legend.
internal fun axisLayouts(
    axes: List<ChartAxis>,
    window: LongRange,
    height: Float,
    text: PlotText,
): List<AxisLayout> {
    val distance = if (height <= text.pixels(SMALL_PLOT)) SMALL_TICK_DISTANCE else TICK_DISTANCE
    val length =
        AxisLength(
            length = height.toDouble(),
            minimumDistance = maxOf(a = text.pixels(distance), b = text.lineHeight).toDouble(),
        )
    val shown = axes.filter { !it.isHidden }
    val left = shown.firstOrNull { it.key.style.placement != Placement.RIGHT }
    val right = shown.firstOrNull { it !== left }
    return axes.map { axis ->
        val values = axis.valueAxis(window, length)
        val isLabelled = axis === left || axis === right
        AxisLayout(
            axis = axis,
            values = values,
            ticks =
                if (isLabelled) {
                    values.ticks
                        .zip(axis.labels(values).map { text.measure(it) })
                        .upTo(axis.key.lastLabel)
                } else {
                    emptyList()
                },
            title =
                axis.key.title
                    ?.takeIf { isLabelled }
                    ?.measured(height, text),
            isRight = axis === right,
            thresholdDash = text.thresholdDash(),
        )
    }
}

// Ported from CandlestickPanel in public/app/plugins/panel/candlestick/CandlestickPanel.tsx of Grafana 13.4.0
// (AGPL-3.0-only).
private fun <T> List<Pair<Double, T>>.upTo(last: Double?): List<Pair<Double, T>> {
    val end = if (last == null) -1 else indexOfFirst { (value, _) -> value >= last }
    return if (end < 0) this else take(end + 1)
}

private fun AxisName.measured(
    height: Float,
    text: PlotText,
): TextLayoutResult? =
    if (isOwn) {
        text.measure(this.text).takeIf { it.size.width <= height }
    } else {
        text.measure(this.text, maxWidth = height)
    }
