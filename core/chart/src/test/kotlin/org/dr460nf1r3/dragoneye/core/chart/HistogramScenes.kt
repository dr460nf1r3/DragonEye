package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleTimes
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import kotlin.math.pow

private const val SAMPLES = 400
private val HISTOGRAM = HistogramContent(SAMPLE_LEGEND)
private val MILLISECONDS = FieldOptions(unit = "ms")

// More of the values are near the middle than far from it, and each run has the same ones.
private fun bell(
    middle: Double,
    spread: Double,
): List<Double> =
    List(SAMPLES) { index ->
        val parts = listOf(37, 61, 83, 97).sumOf { step -> index * step % 101 / 100.0 - 0.5 }
        middle + spread * parts
    }

private val LATENCIES: PanelData =
    sampleData(
        sampleSeries("shop", bell(middle = 120.0, spread = 60.0)),
        sampleSeries("search", bell(middle = 180.0, spread = 45.0)),
    )

/** Four values in three buckets of the size 10. */
internal val FEW_VALUES =
    PanelScene(
        samplePanel(HISTOGRAM.copy(bucketSize = 10.0), MILLISECONDS, title = "Latency"),
        sampleData(sampleSeries("shop", listOf(1.0, 2.0, 15.0, 35.0))),
    )

internal val HISTOGRAM_SCENES: Map<String, PanelScene> =
    mapOf(
        "histogram" to latencies(),
        "histogram_stacked" to latencies(options = stacked(Stacking.Mode.NORMAL)),
        "histogram_percent" to latencies(options = stacked(Stacking.Mode.PERCENT)),
        "histogram_combined" to
            latencies(
                HISTOGRAM.copy(
                    isCombined = true,
                    bucketSize = 20.0,
                    legend =
                        SAMPLE_LEGEND.copy(isTable = true, calculations = listOf(Calculation.Standard.MAX)),
                ),
            ),
        "histogram_classic" to
            PanelScene(
                samplePanel(HISTOGRAM, FieldOptions(unit = "s"), title = "Duration of the requests"),
                sampleData(classicBuckets()),
            ),
        "histogram_native" to
            PanelScene(
                samplePanel(HISTOGRAM, FieldOptions(unit = "s"), title = "Duration of the requests"),
                sampleData(nativeBuckets()),
            ),
    )

private fun latencies(
    content: HistogramContent = HISTOGRAM,
    options: FieldOptions = MILLISECONDS,
) = PanelScene(samplePanel(content, options, title = "Latency"), LATENCIES)

private fun stacked(mode: Stacking.Mode) = MILLISECONDS.copy(graph = GraphStyle(stacking = Stacking(mode, group = "A")))

private fun classicBuckets(): Frame {
    val counts = mapOf("0.01" to 12.0, "0.05" to 80.0, "0.1" to 240.0, "0.5" to 95.0, "1" to 20.0, "+Inf" to 3.0)
    val buckets = counts.map { (limit, count) -> sampleField(limit, Column.Numbers(listOf(count, count))) }
    return Frame(
        refId = "A",
        name = null,
        fields = listOf(sampleTimes(2)) + buckets,
        type = Frame.Type.HEATMAP_ROWS,
    )
}

private fun nativeBuckets(): Frame {
    val limits = List(25) { 2.0.pow(it / 4.0 - 8) }
    val counts = List(24) { if (it in 9..10) 0.0 else 100.0 - (it - 14.0) * (it - 14.0) / 2 }
    return Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                sampleField("xMin", Column.Numbers(limits.dropLast(1))),
                sampleField("xMax", Column.Numbers(limits.drop(1))),
                sampleField("shop", Column.Numbers(counts)),
            ),
        type = Frame.Type.HISTOGRAM,
    )
}
