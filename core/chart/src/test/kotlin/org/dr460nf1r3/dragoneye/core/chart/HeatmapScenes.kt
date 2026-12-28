package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Colors
import java.time.Duration
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

private const val FEW_COLUMNS = 24
private const val COLUMNS = 40
private val LENGTH: Duration = SAMPLE_RANGE.run { Duration.between(start, end) }
private val SECONDS = HeatmapContent(axis = Axis(unit = "s"))
private val BUCKET_LIMITS = listOf("0.005", "0.01", "0.025", "0.05", "0.1", "0.25", "0.5", "1", "2.5", "+Inf")

/** Two buckets in four columns. The last column has 3 values up to 1 s and 40 values up to 2 s. */
internal val FEW_BUCKETS =
    PanelScene(
        samplePanel(SECONDS, title = "Latency"),
        sampleData(rows("1" to listOf(1.0, 0.0, 8.0, 3.0), "2" to listOf(4.0, 2.0, 5.0, 40.0))),
    )

internal val HEATMAP_SCENES: Map<String, PanelScene> =
    mapOf(
        "heatmap" to scene(classicBuckets()),
        "heatmap_native" to scene(nativeBuckets()),
        "heatmap_opacity" to
            scene(
                classicBuckets(),
                SECONDS.copy(
                    colors = Colors(fill = "dark-orange", exponent = 0.5),
                    axis = Axis(unit = "s", placement = Placement.RIGHT, isReversed = true),
                    cellGap = 3,
                ),
            ),
        "heatmap_spectral" to scene(classicBuckets(), SECONDS.copy(colors = Colors(scheme = "Spectral"))),
        "heatmap_calculated" to
            PanelScene(
                samplePanel(
                    HeatmapContent(
                        calculation = Calculation(time = Buckets("10m"), values = Buckets("10", isCount = true)),
                    ),
                    title = "Load",
                ),
                sampleData(loads("web", start = 0), loads("db", start = 40)),
            ),
        "heatmap_several" to
            PanelScene(
                samplePanel(SECONDS.copy(hasLegend = false), title = "Two services"),
                sampleData(nativeBuckets(FEW_COLUMNS), nativeBuckets(FEW_COLUMNS)),
            ),
    )

private fun scene(
    buckets: Frame,
    content: HeatmapContent = SECONDS,
) = PanelScene(samplePanel(content, title = "Duration of the requests"), sampleData(buckets))

private fun loads(
    name: String,
    start: Int,
) = sampleSeries(name, List(180) { 50 + 35 * sin((it + start) / 25.0) + it * 37 % 11 }, Duration.ofMinutes(1))

internal fun rows(vararg buckets: Pair<String, List<Double>>): Frame =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(timesOf(columns = buckets.first().second.size)) +
                buckets.map { (limit, counts) ->
                    sampleField(limit, Column.Numbers(counts)).copy(labels = mapOf("le" to limit), displayName = limit)
                },
        type = Frame.Type.HEATMAP_ROWS,
    )

// Prometheus counts up to the time of a sample, so the first column ends one step after the start.
private fun timesOf(columns: Int): Field {
    val step = LENGTH.dividedBy(columns.toLong())
    val ends = List(columns) { (SAMPLE_RANGE.start + step.multipliedBy(it + 1L)).toEpochMilli() }
    return sampleField("xMax", Column.Times(ends))
}

private fun classicBuckets(): Frame {
    val middle = BUCKET_LIMITS.size / 2.0
    val counts = BUCKET_LIMITS.indices.map { bucket -> List(COLUMNS) { countAt(it, bucket - middle) } }
    return rows(*BUCKET_LIMITS.zip(counts).toTypedArray())
}

// The middle of the values goes up and down, and there are fewer of them far from it.
private fun countAt(
    column: Int,
    distance: Double,
): Double {
    val middle = 1.6 * sin(column / 7.0) - 0.5
    return Math.floor(120 * 0.35.pow(abs(distance - middle)))
}

private fun nativeBuckets(columns: Int = COLUMNS): Frame {
    val ends = (timesOf(columns).column as Column.Times).epochMilliseconds
    val cells =
        (0..<columns).flatMap { column ->
            val buckets = (-14..10).map { Triple(first = column, second = it, third = countAt(column, it / 3.0)) }
            buckets.filter { (_, _, count) -> count > 1 }
        }
    return Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                sampleField("xMax", Column.Times(cells.map { ends[it.first] })),
                sampleField("yMin", Column.Numbers(cells.map { 0.1 * 2.0.pow(it.second / 2.0) })),
                sampleField("yMax", Column.Numbers(cells.map { 0.1 * 2.0.pow((it.second + 1) / 2.0) })),
                sampleField("count", Column.Numbers(cells.map { it.third })),
            ),
        type = Frame.Type.HEATMAP_CELLS,
    )
}
