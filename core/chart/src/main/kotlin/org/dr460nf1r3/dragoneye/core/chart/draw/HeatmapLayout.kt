package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapScale
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement

private val GAP = 6.dp

// In heights of a line, so that a larger text gets more space.
private const val LINES_PER_LABEL = 1.5f
private const val MAX_LABEL_SHARE = 0.35f

/** Everything about a heatmap that depends on its size. */
internal data class HeatmapLayout(
    val frame: PlotFrame,
    /** The labels of the buckets with the place of their middle. */
    val ticks: List<Pair<Float, TextLayoutResult>>,
    val timeLabels: List<Pair<Float, TextLayoutResult>>,
    val isRight: Boolean,
)

internal fun heatmapLayout(
    scale: HeatmapScale,
    placement: Placement,
    window: LongRange,
    size: Size,
    text: PlotText,
    labels: PlaceLabels,
): HeatmapLayout {
    val gap = text.pixels(GAP)
    val top = text.lineHeight / 2
    val height = (size.height - top - text.lineHeight - gap).coerceAtLeast(1f)
    val distance =
        AxisLength(length = height.toDouble(), minimumDistance = (text.lineHeight * LINES_PER_LABEL).toDouble())
    val ticks =
        if (placement == Placement.HIDDEN) {
            emptyList()
        } else {
            scale.ticks(distance).map { (place, name) ->
                top + (1 - place.toFloat()) * height to text.measure(name, maxWidth = size.width * MAX_LABEL_SHARE)
            }
        }
    val space = ticks.maxOfOrNull { (_, label) -> label.size.width + gap } ?: 0f
    val isRight = placement == Placement.RIGHT
    val left = if (isRight) 0f else space
    val right = (if (isRight) size.width - space else size.width).coerceAtLeast(left + 1)
    val frame = PlotFrame(Rect(left = left, top = top, right = right, bottom = top + height), window)
    return HeatmapLayout(
        frame = frame,
        ticks = ticks,
        timeLabels = labels.labelsOf(frame = frame, text = text, width = size.width),
        isRight = isRight,
    )
}
