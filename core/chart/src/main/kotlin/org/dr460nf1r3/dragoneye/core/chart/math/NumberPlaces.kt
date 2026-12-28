package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.exp
import kotlin.math.ln

private const val STEPS = 1L shl 40
private const val LARGEST_ZOOM = 1L shl 20

// A number outside the axis keeps its direction, but its place must stay far from the largest whole number.
private val DRAWABLE = -1000.0..1000.0

/**
 * A horizontal axis of numbers, which is logarithmic with a [base] of 2 or 10. It gives each number a whole place, so
 * the plot, the gestures and the cursor are the same as on an axis of time.
 */
internal class NumberPlaces(
    val bounds: Bounds,
    val base: Int? = null,
) {
    private val scale: ValueScale = if (base == null) LinearScale(bounds) else LogScale(bounds)

    val window: LongRange = 0..STEPS
    val reach: ViewReach = ViewReach(lengths = STEPS / LARGEST_ZOOM..STEPS, bounds = window)

    /** Null for a number that the axis cannot show, for example zero on a logarithmic one. */
    fun placeOf(value: Double): Long? =
        scale.fraction(value).takeIf(Double::isFinite)?.let { Math.round(it.coerceIn(DRAWABLE) * STEPS) }

    fun valueAt(place: Long): Double {
        val fraction = place.toDouble() / STEPS
        return if (base == null) {
            bounds.min + fraction * (bounds.max - bounds.min)
        } else {
            exp(ln(bounds.min) + fraction * (ln(bounds.max) - ln(bounds.min)))
        }
    }

    /** The round numbers in the visible [window]. */
    fun ticks(
        window: LongRange,
        size: AxisLength,
    ): ValueAxis {
        val visible = Bounds(min = valueAt(window.first), max = valueAt(window.last))
        val powers = if (base == null) emptyList() else logTicks(visible, size, radixOf(base))
        return if (powers.size > 1) {
            ValueAxis(LogScale(visible), powers)
        } else {
            linearAxis(emptySequence(), AxisLimits(min = visible.min, max = visible.max), size)
        }
    }
}
