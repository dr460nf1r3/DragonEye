package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/**
 * Measures the labels of a plot, which all have the same [style]. The labels of a large result are measured on another
 * thread, and the cache of the [measurer] is only for one thread at a time.
 */
internal class PlotText(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val density: Density,
) {
    private val digit = measure("1").size
    val lineHeight: Float = digit.height.toFloat()
    val digitWidth: Float = digit.width.toFloat()

    fun measure(
        text: String,
        maxWidth: Float = Float.POSITIVE_INFINITY,
        overflow: TextOverflow = TextOverflow.Ellipsis,
    ): TextLayoutResult =
        synchronized(measurer) {
            measurer.measure(
                text = text,
                style = style,
                overflow = overflow,
                maxLines = 1,
                constraints =
                    if (maxWidth.isFinite()) {
                        Constraints(maxWidth = maxWidth.toInt().coerceAtLeast(0))
                    } else {
                        Constraints()
                    },
            )
        }

    /** The [lines] below each other, with one middle. */
    fun measureLines(lines: List<String>): TextLayoutResult =
        synchronized(measurer) {
            measurer.measure(text = lines.joinToString("\n"), style = style.copy(textAlign = TextAlign.Center))
        }

    fun widthOf(text: String): Float = measure(text).size.width.toFloat()

    fun pixels(size: Dp): Float = with(density) { size.toPx() }
}
