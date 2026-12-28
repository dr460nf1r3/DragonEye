package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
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
) {
    val warmth: FloatArray = FloatArray(columns * rows)
    private val weights = HashMap<IntOffset, Float>()

    /** The place [at] is in cells. */
    fun add(
        at: Offset,
        weight: Float,
    ) {
        val cell = IntOffset(x = floor(at.x).toInt(), y = floor(at.y).toInt())
        weights[cell] = (weights[cell] ?: 0f) + weight
    }

    /** Each row is warm as far as its [reach], and it becomes colder in the last part of it, the [blur]. */
    fun spread(
        reach: Float,
        blur: Float,
    ) {
        val steps = reach.toInt()
        val side = 2 * steps + 1
        val kernel =
            FloatArray(side * side) { index ->
                val distance =
                    Offset(x = index % side - steps.toFloat(), y = index / side - steps.toFloat()).getDistance()
                val share = (reach - distance) / blur.coerceAtLeast(1f)
                -ln(1 - share.coerceIn(minimumValue = 0f, maximumValue = FULL))
            }
        weights.forEach { (cell, weight) ->
            for (row in 0 until side) {
                val y = cell.y - steps + row
                if (y in 0..<rows) {
                    stampRow(
                        cell = cell,
                        weight = weight,
                        y = y,
                        kernel = kernel.copyOfRange(fromIndex = row * side, toIndex = (row + 1) * side),
                    )
                }
            }
        }
        warmth.indices.forEach { warmth[it] = 1 - exp(-warmth[it]) }
    }

    private fun stampRow(
        cell: IntOffset,
        weight: Float,
        y: Int,
        kernel: FloatArray,
    ) {
        val left = cell.x - kernel.size / 2
        kernel.forEachIndexed { step, share ->
            if (left + step in 0 until columns) warmth[y * columns + left + step] += weight * share
        }
    }
}
