package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.format.Region

internal data class TimePlaceLabels(
    private val region: Region,
) : PlaceLabels {
    override fun labelsOf(
        frame: PlotFrame,
        text: PlotText,
        width: Float,
    ): List<Pair<Float, TextLayoutResult>> = timeLabelsOf(frame = frame, region = region, text = text, width = width)
}
