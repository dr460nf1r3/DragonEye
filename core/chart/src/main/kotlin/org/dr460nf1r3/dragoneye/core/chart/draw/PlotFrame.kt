package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

// Points far outside keep the direction of their line, but a coordinate must stay a normal number.
private val DRAWABLE = -100.0..100.0

/**
 * Gives times and values their place in the [area] on the screen. Time always goes from left to right. A chart whose
 * samples have a width shows this [margin] on both sides of the time that the user sees, and the [window] has it too.
 */
internal class PlotFrame(
    val area: Rect,
    val window: LongRange,
    val margin: Long = 0,
) {
    private val length = (window.last - window.first).coerceAtLeast(1).toDouble()

    fun xOf(time: Long): Float = area.left + ((time - window.first) / length).coerceIn(DRAWABLE).toFloat() * area.width

    fun time(x: Float): Long =
        window.first + ((x - area.left) / area.width * length).toLong().coerceIn(0L..length.toLong())

    /** The same place on the screen while the user sees another [view] of the time. */
    fun movedTo(view: LongRange): PlotFrame =
        PlotFrame(area = area, window = view.first - margin..view.last + margin, margin = margin)

    /** NaN for a value without a place on the [scale], for example zero on a logarithmic one. It must not be drawn. */
    fun yOf(
        value: Double,
        scale: ValueScale,
    ): Float = area.bottom - scale.fraction(value).coerceIn(DRAWABLE).toFloat() * area.height

    /** Where a bar or an area starts. Without a place for its [base], this is the lower end of the axis. */
    fun startOf(
        base: Double,
        scale: ValueScale,
    ): Float = yOf(base, scale).let { if (it.isNaN()) area.bottom else it }

    /** The place of [y] from 0 at the bottom of the plot to 1 at its top. */
    fun heightAt(y: Float): Float = ((area.bottom - y) / area.height).coerceIn(minimumValue = 0f, maximumValue = 1f)

    fun milliseconds(pixels: Float): Long = (pixels / area.width * length).toLong()
}
