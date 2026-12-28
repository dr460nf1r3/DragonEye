package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.GaugeRange
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

/**
 * A brush for each number of thresholds that a value can pass, because an animation of the value must not make one for
 * each frame. The [brushOf] gets the colours of the passed thresholds and their places, at least two of them.
 */
internal class PassedBrushes(
    private val ranges: List<GaugeRange>,
    own: ChartColor,
    colors: ChartColors,
    brushOf: (List<Color>, List<Float>) -> Brush,
) {
    private val brushes =
        List(ranges.size + 1) { count ->
            val passed = ranges.take(count)
            val shown = passed.map { colors.colorOf(it.severity) }.ifEmpty { listOf(colors.colorOf(own)) }
            if (shown.size == 1) {
                brushOf(shown + shown, listOf(0f, 1f))
            } else {
                brushOf(shown, passed.map { it.start })
            }
        }

    fun brushAt(share: Float): Brush = brushes[ranges.count { it.start <= share }]
}
