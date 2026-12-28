package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows
import kotlin.math.ceil
import kotlin.math.sqrt

private const val CENTERED = "centered"
private const val VARIANCE = "variance"
private const val DEVIATION = "stdDev"

/**
 * Calculates with the values around each row. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.Window.values(frames: List<Frame>): ValueSource {
    if (windowSize <= 0) throw calculationProblem("Window size must be larger than 0")
    return { frame ->
        selectedField(field, frame, frames)?.let { selected ->
            val length = if (windowSizeMode == CalculateOptions.PERCENTAGE) frame.rows else 1
            Column.Numbers(movingValues(selected.column.numericCells(), ceil(windowSize * length).toInt()))
        }
    }
}

private fun CalculateOptions.Window.movingValues(
    values: List<Double?>,
    size: Int,
): List<Double> {
    val isCentered = windowAlignment == CENTERED
    val before = if (isCentered) size / 2 else size - 1
    val after = size - 1 - before
    return when (reducer) {
        CalculateOptions.MEAN -> if (isCentered) movingMeans(values, before, after) else trailingMeans(values, size)
        VARIANCE -> movingVariances(values, before, after)
        DEVIATION -> movingVariances(values, before, after).map(::sqrt)
        else -> throw unsupportedReducer(reducer)
    }
}

// Grafana takes the value that leaves the window from the total only in a row that has a value.
private fun trailingMeans(
    values: List<Double?>,
    size: Int,
): List<Double> {
    val window = MovingMean()
    return values.mapIndexed { row, value ->
        if (value != null) {
            window.add(value)
            values.getOrNull(row - size)?.let(window::remove)
        }
        window.mean
    }
}

private fun movingMeans(
    values: List<Double?>,
    before: Int,
    after: Int,
): List<Double> {
    val window = MovingMean()
    values.take(after).filterNotNull().forEach(window::add)
    return values.indices.map { row ->
        values.getOrNull(row + after)?.let(window::add)
        values.getOrNull(row - before - 1)?.let(window::remove)
        window.mean
    }
}

private fun movingVariances(
    values: List<Double?>,
    before: Int,
    after: Int,
): List<Double> {
    val size = before + 1 + after
    val window = MovingVariance()
    return values.indices.map { row ->
        if (row % size == 0) {
            val start = (row - before).coerceAtLeast(0)
            window.restart(values.subList(fromIndex = start, toIndex = (row + after + 1).coerceAtMost(values.size)))
        } else {
            values.getOrNull(row + after)?.let(window::add)
            values.getOrNull(row - before - 1)?.let(window::remove)
        }
        window.variance
    }
}
