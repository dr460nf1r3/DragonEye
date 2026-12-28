package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.AxisName
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement

private val GAP = 6.dp
private val POINT_BASE = 3.dp
private val POINT_LINE_FACTOR = 2.dp
private val MAX_BAR_WIDTH = 200.dp
private val TICK_DISTANCE = 30.dp
private val SMALL_TICK_DISTANCE = 15.dp
private val SMALL_PLOT = 150.dp

/** Everything about a time series plot that depends on its size. */
internal data class PlotLayout(
    val frame: PlotFrame,
    val axes: List<AxisLayout>,
    val timeLabels: List<Pair<Float, TextLayoutResult>>,
    val shapes: List<SeriesShape>,
)

internal fun plotLayout(
    model: TimeSeriesModel,
    size: Size,
    labels: PlaceLabels,
    text: PlotText,
): PlotLayout {
    val layout = axesLayout(model = model, size = size, labels = labels, text = text)
    return layout.copy(shapes = layout.seriesShapes(text))
}

private fun PlotLayout.seriesShapes(text: PlotText): List<SeriesShape> =
    axes.flatMap { layout ->
        layout.axis.drawnSeries.map { series ->
            val diameter = POINT_BASE + POINT_LINE_FACTOR * series.style.lineWidth
            val sizes = ShapeSizes(pointDiameter = text.pixels(diameter), maxBarWidth = text.pixels(MAX_BAR_WIDTH))
            seriesShape(series = series, frame = frame, scale = layout.values.scale, sizes = sizes)
        }
    }

/** The axes without a drawing of the series, for a chart that has another one. */
internal fun axesLayout(
    model: TimeSeriesModel,
    size: Size,
    labels: PlaceLabels,
    text: PlotText,
): PlotLayout {
    val axes = axisLayouts(axes = model.axes, window = model.window, height = plotHeight(size, text), text = text)
    val frame = PlotFrame(area = plotArea(axes, size, text), window = model.window)
    return axes.layoutIn(frame = frame, size = size, labels = labels, text = text)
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

/** The height of a plot between its labels, which have a half line above it and one line below it. */
internal fun plotHeight(
    size: Size,
    text: PlotText,
): Float = (size.height - text.lineHeight / 2 - text.lineHeight - text.pixels(GAP)).coerceAtLeast(1f)

internal fun plotArea(
    axes: List<AxisLayout>,
    size: Size,
    text: PlotText,
): Rect {
    val top = text.lineHeight / 2
    val left = axes.filter { !it.isRight }.sumOf { it.space(text).toDouble() }.toFloat()
    val right = axes.filter { it.isRight }.sumOf { it.space(text).toDouble() }.toFloat()
    return Rect(
        left = left,
        top = top,
        right = (size.width - right).coerceAtLeast(left + 1),
        bottom = top + plotHeight(size, text),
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
