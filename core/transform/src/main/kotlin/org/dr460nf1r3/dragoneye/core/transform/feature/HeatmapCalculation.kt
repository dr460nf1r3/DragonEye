package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.standard.scriptNumber

private const val DEFAULT_X_BUCKETS = 20.0
private const val DEFAULT_Y_BUCKETS = 10.0
private const val COLUMNS = 3

// The start of a bucket is at most one size away from a value, and must be finite too.
private const val LARGEST_SIZE = Double.MAX_VALUE / 16

/**
 * One frame with a row for each cell of the heatmap: its start, its lower limit and the number of values. The [window]
 * is the time range of the panel. Without it, the cells begin and end with the values. A value that is missing or not
 * finite is in no cell. Grafana counts a missing one as zero.
 *
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun calculateHeatmapFromData(
    frames: List<Frame>,
    options: HeatmapBuckets,
    window: LongRange? = null,
): Outcome<Frame> = heatmapOutcome { heatmapCells(frames, options, window) }

/** The same as [calculateHeatmapFromData] for a step, so it throws a [TransformationProblem]. */
internal fun heatmapCells(
    frames: List<Frame>,
    options: HeatmapBuckets,
    window: LongRange? = null,
): Frame {
    val series = frames.flatMap(::seriesOf)
    val (xField, yField) = series.firstOrNull() ?: throw TransformationProblem("no heatmap fields found")
    val points = series.flatMap { (time, field) -> pointsOf(time, field) }
    if (points.isEmpty()) throw TransformationProblem("no values found")
    val xAxis = timeAxis(options.xBuckets, points.map { it.first }, window)
    val yAxis = valueAxis(options.yBuckets, points.map { it.second })
    checkSize(rows = xAxis.count * yAxis.count, columns = COLUMNS)
    return heatmapFrame(
        cells =
            countsOf(
                points = points,
                xAxis = xAxis,
                yAxis = yAxis,
                isPositiveOnly = options.yBuckets.base != null,
            ),
        axes = xAxis to yAxis,
        xField = xField,
        yField = yField.copy(options = yField.options.scaledBy(options.yBuckets.scale)),
    )
}

private fun seriesOf(frame: Frame): List<Pair<Field, Field>> {
    val time = frame.fields.find { it.column is Column.Times }
    return if (time == null) emptyList() else frame.fields.filter { it.column is Column.Numbers }.map { time to it }
}

private fun pointsOf(
    time: Field,
    field: Field,
): List<Pair<Double, Double>> =
    time.column.numbers().zip(field.column.numbers()).mapNotNull { (x, y) ->
        if (x == null || y == null || !y.isFinite()) null else x to y
    }

private fun timeAxis(
    options: HeatmapAxis,
    values: List<Double>,
    window: LongRange?,
): BucketAxis {
    if (options.scale?.type == HeatmapAxis.Type.LOG) {
        throw TransformationProblem("X axis only supports linear buckets")
    }
    val lowest = window?.run { first.toDouble() } ?: values.min()
    val highest = window?.run { last.toDouble() } ?: values.max()
    val value = options.value.orEmpty()
    val isDuration = options.mode == HeatmapAxis.Mode.SIZE
    val given = (if (isDuration) bucketMilliseconds(value)?.toDouble() else scriptNumber(value))?.usable()
    val size =
        when {
            given == null -> niceTimeSize(bucketShare(lowest, highest, DEFAULT_X_BUCKETS))
            options.mode == HeatmapAxis.Mode.COUNT -> niceTimeSize(bucketShare(lowest, highest, given))
            else -> given
        }
    return BucketAxis(lowest = lowest, highest = highest, size = size)
}

private fun valueAxis(
    options: HeatmapAxis,
    values: List<Double>,
): BucketAxis {
    val base = options.base
    val placed = if (base == null) values else values.filter { it > 0 }
    if (placed.isEmpty()) throw TransformationProblem("no values found")
    val lowest = placed.min()
    val highest = placed.max()
    val given = scriptNumber(options.value.orEmpty()).usable()
    val size =
        when {
            base != null -> (1 / (given ?: 1.0)).coerceAtMost(LARGEST_SIZE)
            given == null -> niceNumberSize(bucketShare(lowest, highest, DEFAULT_Y_BUCKETS))
            options.mode == HeatmapAxis.Mode.COUNT -> niceNumberSize(bucketShare(lowest, highest, given))
            else -> given
        }
    return BucketAxis(lowest = lowest, highest = highest, size = size, base = base)
}

private val HeatmapAxis.base: Int? get() = scale?.run { log.takeIf { type == HeatmapAxis.Type.LOG } }

private fun Double.usable(): Double? = takeIf { isFinite() && it > 0 }

private fun bucketShare(
    lowest: Double,
    highest: Double,
    count: Double,
): Double = (count - 1).coerceAtLeast(1.0).let { gaps -> highest / gaps - lowest / gaps }.coerceAtMost(LARGEST_SIZE)

private fun countsOf(
    points: List<Pair<Double, Double>>,
    xAxis: BucketAxis,
    yAxis: BucketAxis,
    isPositiveOnly: Boolean,
): IntArray {
    val counts = IntArray((xAxis.count * yAxis.count).toInt())
    points.filter { (_, y) -> !isPositiveOnly || y > 0 }.forEach { (x, y) ->
        val column = xAxis.placeOf(x)
        val row = yAxis.placeOf(y)
        if (column != null && row != null) counts[column * yAxis.count.toInt() + row]++
    }
    return counts
}

private fun FieldOptions.scaledBy(scale: HeatmapAxis.Distribution?): FieldOptions {
    val style = graph ?: GraphStyle()
    val axis = (style.axis ?: GraphStyle.Axis()).copy(scale = if (scale == null) Scale.Linear else scale.toScale())
    return copy(graph = style.copy(axis = axis))
}
