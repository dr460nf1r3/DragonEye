package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed
import org.dr460nf1r3.dragoneye.core.transform.standard.scriptNumber

private const val DEFAULT_FACTOR = 1.5
private const val UPPER_LIMIT = "le"
private const val LOWER_LIMIT = "ge"
private const val MAX_COLUMNS_OF_CELLS = 4

/**
 * How much larger than a bucket the next one is, from the last two [buckets]. If they do not grow, it is [default].
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun bucketFactor(
    buckets: List<Double>,
    default: Double = DEFAULT_FACTOR,
): Double {
    val ratio = if (buckets.size < 2) default else buckets.last() / buckets[buckets.lastIndex - 1]
    return if (ratio > 1 && ratio.isFinite()) ratio else default
}

/**
 * Makes a row for each cell of a [frame] whose first field is the horizontal axis and whose number fields are the
 * buckets, from the lowest one to the highest one. The counts are those of one bucket and not the sum up to it.
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun rowsToCellsHeatmap(
    frame: Frame,
    options: HeatmapRowOptions = HeatmapRowOptions(),
): Outcome<HeatmapRowCells> =
    heatmapOutcome {
        val buckets = frame.fields.drop(1).filter { it.column is Column.Numbers }
        val xField = frame.fields.firstOrNull()
        if (xField == null || buckets.isEmpty()) {
            throw TransformationProblem("No numeric fields found for heatmap")
        }
        checkSize(rows = xField.column.size.toLong() * buckets.size, columns = MAX_COLUMNS_OF_CELLS)
        val isTime = xField.column is Column.Times
        val x = xField.column.rowsAt(IntArray(xField.column.size * buckets.size) { it / buckets.size })
        val fields =
            listOf(fieldNamed(if (isTime) "xMax" else "x", x, xField.options)) +
                limitsOf(buckets, xField.column.size, options) + countsOf(buckets, xField.column.size, options)
        HeatmapRowCells(
            frame = Frame(refId = frame.refId, name = null, fields = fields, type = Frame.Type.HEATMAP_CELLS),
            names = if (options.scale == null) namesOf(frame, buckets, options.format) else null,
        )
    }

private fun limitsOf(
    buckets: List<Field>,
    width: Int,
    options: HeatmapRowOptions,
): List<Field> =
    if (options.scale == null) {
        val places = buckets.indices.map(Int::toDouble)
        listOf(fieldNamed(sideOf(buckets, options.layout), repeated(places, width), FieldOptions(unit = "short")))
    } else {
        val label = buckets.labelName()
        val limits = buckets.map { scriptNumber(it.labels[label] ?: it.name) }
        val factor = bucketFactor(limits)
        val next = if (limits.last() == 0.0) factor else limits.last() * factor
        val unit = FieldOptions(unit = buckets.first().options.unit)
        listOf(
            fieldNamed("yMin", repeated(limits, width), unit),
            fieldNamed("yMax", repeated(limits.drop(1) + next, width), FieldOptions()),
        )
    }

private fun List<Field>.labelName(): String? = first().labels.keys.firstOrNull()

private fun repeated(
    values: List<Double>,
    times: Int,
) = Column.Numbers(List(times) { values }.flatten())

private fun sideOf(
    buckets: List<Field>,
    layout: HeatmapCellLayout,
): String {
    val labels = buckets.first().labels
    return when (layout) {
        HeatmapCellLayout.LE -> {
            "yMax"
        }

        HeatmapCellLayout.GE -> {
            "yMin"
        }

        HeatmapCellLayout.UNKNOWN -> {
            "y"
        }

        HeatmapCellLayout.AUTO -> {
            if (UPPER_LIMIT in labels) {
                "yMax"
            } else if (LOWER_LIMIT in labels) {
                "yMin"
            } else {
                "y"
            }
        }
    }
}

private fun countsOf(
    buckets: List<Field>,
    width: Int,
    options: HeatmapRowOptions,
): Field {
    val values = buckets.map { it.column.numbers() }
    val counts = Column.Numbers(List(width * buckets.size) { values[it % buckets.size][it / buckets.size] })
    val defaultName = if (options.scale == null) "Value" else "count"
    return fieldNamed(options.valueName.orEmpty().ifEmpty { defaultName }, counts, buckets.first().options)
}

private fun namesOf(
    frame: Frame,
    buckets: List<Field>,
    format: ((Double) -> String)?,
): HeatmapBucketNames {
    val display = buckets.map { sourceName(it, frame, listOf(frame)) }
    val label = buckets.labelName()
    return HeatmapBucketNames(
        display =
            display.map { name ->
                scriptNumber(name).takeUnless(Double::isNaN)?.let { format?.invoke(it) } ?: name
            },
        labelName = label,
        labels = label?.let { buckets.map { bucket -> bucket.labels[it].orEmpty() } },
        lowest = if (label == UPPER_LIMIT) format?.invoke(0.0) ?: "0.0" else null,
    )
}
