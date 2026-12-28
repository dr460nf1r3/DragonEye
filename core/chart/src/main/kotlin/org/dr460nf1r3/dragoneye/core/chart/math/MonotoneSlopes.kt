package org.dr460nf1r3.dragoneye.core.chart.math

/**
 * The slope of a smooth curve at each point. The curve never goes above or below the points next to it, so it does not
 * show a value that the series never had. Ported from src/paths/monotoneCubic.js of uPlot 1.6.32 (MIT).
 */
internal fun monotoneSlopes(
    horizontal: List<Double>,
    vertical: List<Double>,
): List<Double> {
    val sections =
        horizontal.zip(vertical).zipWithNext { (left, start), (right, end) ->
            val width = right - left
            Section(width = width, slope = if (width == 0.0) 0.0 else (end - start) / width)
        }
    return horizontal.indices.map { index ->
        val before = sections.getOrNull(index - 1)
        val after = sections.getOrNull(index)
        if (before != null && after != null) meanSlope(before, after) else (before ?: after)?.slope ?: 0.0
    }
}

private fun meanSlope(
    before: Section,
    after: Section,
): Double {
    val weightBefore = 2 * after.width + before.width
    val weightAfter = after.width + 2 * before.width
    val slope = (weightBefore + weightAfter) / (weightBefore / before.slope + weightAfter / after.slope)
    return if (before.slope * after.slope > 0 && slope.isFinite()) slope else 0.0
}

private data class Section(
    val width: Double,
    val slope: Double,
)
