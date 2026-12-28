package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln

// The logarithm of a full weight would be infinite.
private const val FULL = 0.996f

/**
 * How warm each cell of a heatmap is, from 0 to 1. Rows in the same place cover each other like transparent colours, so
 * the logarithm of what they let through is a sum.
 */
internal class HeatGrid(
    val columns: Int,
    val rows: Int,
    private val reach: Float,
) {
    val warmth: FloatArray = FloatArray(columns * rows)

    // A row outside of the window still warms its edge.
    private val steps = reach.toInt()
    private val side = 2 * steps + 1
    private val wide = columns + 2 * steps
    private val weights = FloatArray(wide * (rows + 2 * steps))

    /** The place [at] is in cells. */
    fun add(
        at: Offset,
        weight: Float,
    ) {
        val column = floor(at.x).toInt() + steps
        val row = floor(at.y).toInt() + steps
        if (column in 0 until wide && row in 0 until rows + 2 * steps) weights[row * wide + column] += weight
    }

    /** Each row is warm as far as the reach, and it becomes colder in the last part of it, the [blur]. */
    fun spread(blur: Float) {
        val kernel =
            FloatArray(side * side) { index ->
                val distance =
                    Offset(x = index % side - steps.toFloat(), y = index / side - steps.toFloat()).getDistance()
                val share = (reach - distance) / blur.coerceAtLeast(1f)
                -ln(1 - share.coerceIn(minimumValue = 0f, maximumValue = FULL))
            }
        weights.forEachIndexed { index, weight ->
            if (weight > 0) {
                stamp(
                    kernel = kernel,
                    weight = weight,
                    left = index % wide - 2 * steps,
                    top = index / wide - 2 * steps,
                )
            }
        }
        warmth.indices.forEach { warmth[it] = 1 - exp(-warmth[it]) }
    }

    private fun stamp(
        kernel: FloatArray,
        weight: Float,
        left: Int,
        top: Int,
    ) {
        for (row in maxOf(a = 0, b = -top) until minOf(a = side, b = rows - top)) {
            for (column in maxOf(a = 0, b = -left) until minOf(a = side, b = columns - left)) {
                warmth[(top + row) * columns + left + column] += weight * kernel[row * side + column]
            }
        }
    }
}
