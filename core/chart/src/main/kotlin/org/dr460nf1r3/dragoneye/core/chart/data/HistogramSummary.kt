package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** What a screen reader says about one series of a histogram. Without a value there is no [range]. */
internal data class HistogramSummary(
    val name: String,
    val total: String,
    val range: Pair<String, String>?,
    val fullest: Pair<String, String>?,
    val fullestCount: String,
)

internal fun HistogramModel.summaries(): List<HistogramSummary> =
    bars.series.map { series ->
        val counts = series.samples.map { it.value ?: 0.0 }
        val filled = counts.indices.filter { counts[it] > 0 }
        val fullest = filled.maxByOrNull { counts[it] }
        HistogramSummary(
            name = series.field.name,
            total = series.textOf(counts.sum()),
            range =
                filled.firstOrNull()?.let { buckets.limitsAt(it).first to buckets.limitsAt(filled.last()).second },
            fullest = fullest?.let(buckets::limitsAt),
            fullestCount = series.textOf(fullest?.let(counts::get) ?: 0.0),
        )
    }

internal fun ChartSeries.textOf(count: Double) = field.display.show(CellValue.Number(count)).text
