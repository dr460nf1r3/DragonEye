package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction

/** How the candles look. The [colors] show the direction, and so does the body: a falling one is filled. */
internal data class CandleStyle(
    val isBars: Boolean,
    val volumeOpacity: Float,
    val colors: Map<Direction, Color>,
)
