package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Side
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapAxis
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapAxis.Distribution
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapBuckets
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapCellLayout
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapRowCells
import org.dr460nf1r3.dragoneye.core.transform.feature.HeatmapRowOptions
import org.dr460nf1r3.dragoneye.core.transform.feature.bucketRowsOf
import org.dr460nf1r3.dragoneye.core.transform.feature.calculateHeatmapFromData
import org.dr460nf1r3.dragoneye.core.transform.feature.rowsToCellsHeatmap

private val LAYOUTS =
    mapOf(
        Side.AUTO to HeatmapCellLayout.AUTO,
        Side.UPPER to HeatmapCellLayout.LE,
        Side.LOWER to HeatmapCellLayout.GE,
        Side.MIDDLE to HeatmapCellLayout.UNKNOWN,
    )

/** The [buckets] are null if a cell has no value of the result, because the app or the data source counted it. */
internal data class HeatmapSource(
    val cells: HeatmapRowCells,
    val buckets: Frame? = null,
)

/**
 * One row for each cell, from the series, from the buckets or from the cells that the data source gives. Null without
 * data.
 * Ported from public/app/plugins/panel/heatmap/fields.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun heatmapCellsOf(
    frames: List<Frame>,
    content: HeatmapContent,
    window: LongRange?,
    region: Region,
): Outcome<HeatmapSource>? {
    val calculation = content.calculation
    val cells = frames.firstOrNull { it.type == Frame.Type.HEATMAP_CELLS }
    val rows = frames.lastOrNull { it.type == Frame.Type.HEATMAP_ROWS }
    return when {
        frames.isEmpty() -> {
            null
        }

        calculation != null -> {
            calculateHeatmapFromData(frames, calculation.toBuckets(), window)
                .then { Outcome.Success(HeatmapSource(HeatmapRowCells(it, names = null))) }
        }

        cells != null -> {
            Outcome.Success(HeatmapSource(HeatmapRowCells(cells, names = null)))
        }

        else -> {
            (rows ?: bucketRowsOf(frames))?.let { buckets ->
                rowsToCellsHeatmap(buckets, content.toRowOptions(region))
                    .then { Outcome.Success(HeatmapSource(it, buckets)) }
            }
        }
    }
}

private fun HeatmapContent.Calculation.toBuckets() =
    HeatmapBuckets(xBuckets = time.toAxis(), yBuckets = values.toAxis().copy(scale = scale.toDistribution()))

private fun HeatmapContent.Buckets.toAxis() =
    HeatmapAxis(mode = if (isCount) HeatmapAxis.Mode.COUNT else HeatmapAxis.Mode.SIZE, value = value)

private fun Scale.toDistribution(): Distribution =
    when (this) {
        Scale.Linear -> {
            Distribution(type = HeatmapAxis.Type.LINEAR)
        }

        is Scale.Logarithmic -> {
            Distribution(type = HeatmapAxis.Type.LOG, log = base)
        }

        is Scale.SymmetricLogarithmic -> {
            Distribution(type = HeatmapAxis.Type.SYMLOG, log = base, linearThreshold = linearThreshold)
        }
    }

// Without a unit or decimals, a name stays as the data source gives it.
private fun HeatmapContent.toRowOptions(region: Region): HeatmapRowOptions {
    val options = FieldOptions(unit = axis.unit, decimals = axis.decimals)
    val display = FieldDisplay(options = options, range = Bounds(min = 0.0, max = 1.0), region = region)
    return HeatmapRowOptions(
        layout = LAYOUTS.getValue(rows.side),
        scale = rows.scale,
        valueName = rows.valueName,
        format =
            if (options == FieldOptions()) {
                null
            } else {
                { limit -> display.show(CellValue.Number(limit)).text }
            },
    )
}
