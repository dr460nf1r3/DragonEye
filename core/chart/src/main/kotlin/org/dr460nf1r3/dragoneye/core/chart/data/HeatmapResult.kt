package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLimits
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.ValueAxis
import org.dr460nf1r3.dragoneye.core.chart.math.countRange
import org.dr460nf1r3.dragoneye.core.chart.math.linearAxis
import org.dr460nf1r3.dragoneye.core.chart.math.logAxis
import org.dr460nf1r3.dragoneye.core.chart.math.symmetricLogAxis
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

// A column would be thinner than a pixel on almost every screen.
private const val MAX_COLUMNS = 2_000
private const val BINARY_BASE = 2
private const val SINGLE_COLUMN_SHARE = 10
private const val MINUTE = 60_000L

/**
 * The buckets of the [fields] over time.
 * Ported from public/app/plugins/panel/heatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun heatmapOf(
    fields: List<PanelField>,
    content: HeatmapContent,
    window: LongRange?,
    region: Region,
): BucketResult<HeatmapModel> {
    val frames = fields.resolvedFrames().filter { it.hasRows() }
    return when (val source = heatmapCellsOf(frames = frames, content = content, window = window, region = region)) {
        null -> {
            BucketResult(null)
        }

        is Outcome.Failure -> {
            BucketResult(null, isTooLarge = source.error is StackError.TooManyRows)
        }

        is Outcome.Success -> {
            HeatmapTable.from(source.value.cells.frame)?.run {
                val columns = columns(scale = content.rows.scale ?: ownScale(), single = singleColumn(window))
                val isTooLarge = columns.size > MAX_COLUMNS
                val isEmpty = columns.all { it.cells.isEmpty() }
                val model =
                    if (isTooLarge ||
                        isEmpty
                    ) {
                        null
                    } else {
                        modelOf(columns = columns, source = source.value, content = content, region = region)
                    }
                BucketResult(model, isTooLarge)
            } ?: BucketResult(null)
        }
    }
}

/** Of several histograms with buckets of their own, a heatmap shows only the first one. */
internal fun histogramsIn(
    fields: List<PanelField>,
    content: HeatmapContent,
): Int =
    if (content.calculation == null) {
        fields.map { it.frame }.distinctBy(System::identityHashCode).count { it.type == Frame.Type.HEATMAP_CELLS }
    } else {
        0
    }

private fun singleColumn(window: LongRange?): Long =
    if (window == null) MINUTE else (window.last - window.first) / SINGLE_COLUMN_SHARE

private fun Frame.hasRows() = fields.isNotEmpty() && fields.all { it.column.size > 0 }

private fun HeatmapTable.modelOf(
    columns: List<HeatmapColumn>,
    source: HeatmapSource,
    content: HeatmapContent,
    region: Region,
): HeatmapModel {
    val names = source.cells.names
    val counts = columns.flatMap { column -> column.cells.map { it.count } }
    val scale = content.rows.scale ?: ownScale()
    val options = if (names == null) content.axis else HeatmapContent.Axis()
    return HeatmapModel(
        columns = columns,
        scale =
            HeatmapScale(
                isReversed = content.axis.isReversed,
                display = limitDisplay(content.axis, region),
                names = names?.run { BucketNames(names = display, side = side, lowest = lowest) },
                axis = axisOf(columns, if (names == null) scale else Scale.Linear, options),
            ),
        range = countRange(counts = counts, shown = content.shown, min = content.colors.min, max = content.colors.max),
        shown = content.shown,
        counts = this.counts.countDisplay(content.shown, region),
        buckets = source.buckets?.let { HeatmapBucketFields(it, region) },
    )
}

// Cells with two limits come from a native histogram, whose buckets grow.
private fun HeatmapTable.ownScale(): Scale =
    limits.options.graph?.run { axis?.scale } ?: if (upper == null) Scale.Linear else Scale.Logarithmic(BINARY_BASE)

private fun axisOf(
    columns: List<HeatmapColumn>,
    scale: Scale,
    options: HeatmapContent.Axis,
): (AxisLength) -> ValueAxis {
    val ends = columns.flatMap { column -> column.cells.flatMap { listOf(it.low, it.high) } }.distinct()
    val limits = AxisLimits(min = options.min, max = options.max)
    val full = AxisLimits(min = options.min ?: ends.min(), max = options.max ?: ends.max())
    return { size ->
        when (scale) {
            Scale.Linear -> {
                linearAxis(ends.asSequence(), full, size)
            }

            is Scale.Logarithmic -> {
                logAxis(values = ends.asSequence(), limits = limits, size = size, base = scale.base)
            }

            is Scale.SymmetricLogarithmic -> {
                symmetricLogAxis(
                    values = ends.asSequence(),
                    limits = limits,
                    size = size,
                    base = scale.base,
                    linearThreshold = scale.linearThreshold,
                )
            }
        }
    }
}

private fun HeatmapTable.limitDisplay(
    axis: HeatmapContent.Axis,
    region: Region,
): FieldDisplay {
    val options = limits.options
    val shown = options.copy(unit = axis.unit ?: options.unit, decimals = axis.decimals ?: options.decimals)
    return FieldDisplay(options = shown, range = UNIT_RANGE, region = region)
}

private fun Field.countDisplay(
    shown: HeatmapContent.Shown,
    region: Region,
): FieldDisplay {
    val own = options.copy(unit = shown.unit ?: options.unit, decimals = shown.decimals ?: options.decimals)
    return FieldDisplay(options = own, range = UNIT_RANGE, region = region)
}

private val UNIT_RANGE = Bounds(min = 0.0, max = 1.0)
