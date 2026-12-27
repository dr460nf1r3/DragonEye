package org.dr460nf1r3.dragoneye.core.chart.math

private const val POINTS_PER_COLUMN = 4

/**
 * The points that change the drawing of a window with this number of pixel [columns]. Each column keeps its first,
 * lowest, highest and last point, so a short spike is not lost. One point on each side keeps the line to the edges.
 */
internal fun List<PlotPoint>.downsample(
    window: LongRange,
    columns: Int,
): List<PlotPoint> {
    val visible = around(window)
    if (columns <= 0 || visible.size <= columns * POINTS_PER_COLUMN) return visible
    val length = (window.last - window.first).coerceAtLeast(1).toDouble()
    return visible
        .groupBy { point -> columnOf((point.time - window.first) / length, columns) }
        .values
        .flatMap { column -> column.outline() }
}

private fun List<PlotPoint>.around(window: LongRange): List<PlotPoint> {
    if (isEmpty()) return this
    val first = indexOfLast { it.time < window.first }.coerceAtLeast(0)
    val last = indexOfFirst { it.time > window.last }.takeIf { it >= 0 } ?: lastIndex
    return slice(first..last)
}

private fun columnOf(
    fraction: Double,
    columns: Int,
): Int = (fraction * columns).toInt().coerceIn(0..<columns)

private fun List<PlotPoint>.outline(): List<PlotPoint> =
    listOf(first(), minBy { it.top }, maxBy { it.top }, last())
        .distinct()
        .sortedBy { it.time }
