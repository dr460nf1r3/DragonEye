package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

/** How many items are next to each other and above each other. */
internal data class GridSize(
    val columns: Int,
    val rows: Int,
)

/**
 * The grid whose [count] items are as large as possible and close to squares.
 * Ported from packages/grafana-ui/src/utils/squares.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun gridSize(
    width: Double,
    height: Double,
    count: Int,
): GridSize {
    if (count <= 1 || width <= 0 || height <= 0) return GridSize(columns = 1, rows = count.coerceAtLeast(1))
    val square = maxOf(a = sideOf(width, height, count), b = sideOf(width = height, height = width, count = count))
    val fitting = floor(clean(width / square)).toInt().coerceAtLeast(1)
    val rows = Math.ceilDiv(count, fitting)
    return GridSize(columns = Math.ceilDiv(count, rows), rows = rows)
}

private fun sideOf(
    width: Double,
    height: Double,
    count: Int,
): Double {
    val parts = ceil(sqrt(count * width / height))
    val across = parts * height / width
    return if (floor(across) * parts < count) height / ceil(across) else width / parts
}
