package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.math.ValueAxis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

/** A value axis with its measured labels. */
internal data class AxisLayout(
    val axis: ChartAxis,
    val values: ValueAxis,
    val ticks: List<Pair<Double, TextLayoutResult>>,
    val title: TextLayoutResult?,
    val isRight: Boolean,
    val thresholdDash: PathEffect,
) {
    val thresholds: List<Thresholds.Step> = axis.thresholds(values)

    val thresholdLines: List<Thresholds.Step> =
        if (axis.thresholdStyle == ThresholdStyle.AREA) emptyList() else linesOf(thresholds)

    /** The width of the labels, without the space between them and the plot. */
    val width: Float = ticks.maxOfOrNull { (_, label) -> label.size.width.toFloat() } ?: 0f
}
