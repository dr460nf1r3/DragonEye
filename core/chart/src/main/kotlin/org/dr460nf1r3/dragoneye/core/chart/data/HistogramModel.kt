package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.fieldName
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.transform.standard.HistogramFields
import org.dr460nf1r3.dragoneye.core.transform.standard.HistogramOptions
import org.dr460nf1r3.dragoneye.core.transform.standard.buildHistogram
import org.dr460nf1r3.dragoneye.core.transform.standard.histogramFieldsOf
import org.dr460nf1r3.dragoneye.core.transform.standard.joinHistograms

// A bar would be thinner than a pixel on almost every screen.
private const val MAX_BUCKETS = 2_000
private const val COUNT_UNIT = "short"
private val HEATMAPS = setOf(Frame.Type.HEATMAP_CELLS, Frame.Type.HEATMAP_ROWS)

/** The [bars] have one sample at the start of each of the [buckets]. */
internal data class HistogramModel(
    val bars: TimeSeriesModel,
    val buckets: HistogramBuckets,
    /** The counts of the [bars] in the table with the limits, for their links. */
    val counts: List<PanelField>,
    /** Shows the limits of the buckets. */
    val limitDisplay: FieldDisplay,
    /** The fields with the values that the bars count, or null if a legend can only calculate with the counts. */
    val sources: List<PanelField>?,
)

/** The keys go from bucket to bucket. Between two stops the counts stay the same. */
internal fun HistogramModel.cursorStops(window: LongRange): CursorStops =
    CursorStops(times = buckets.starts, window = window, isSnapping = false)

/**
 * Counts the values of the [fields], or takes the buckets that the data source counted.
 * Ported from public/app/plugins/panel/histogram/HistogramPanel.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun histogramOf(
    fields: List<PanelField>,
    content: HistogramContent,
    region: Region,
): BucketResult<HistogramModel> {
    val frames = fields.resolvedFrames()
    val known = if (frames.size == 1 || frames.all { it.type in HEATMAPS }) knownHistogram(frames) else null
    val histogram = known ?: buildHistogram(frames, content.toOptions())
    val numbers = fields.filter { it.field.column is Column.Numbers }
    val sources = numbers.takeIf { known == null && !content.isCombined }
    val model = histogram?.let { modelOf(it, sources, region) }
    val isTooLarge =
        if (histogram == null) numbers.any(PanelField::hasNumber) else model.hasTooManyBuckets()
    return BucketResult(model.takeIf { !isTooLarge }, isTooLarge)
}

private fun HistogramModel?.hasTooManyBuckets() = this != null && buckets.rows.size > MAX_BUCKETS

private fun knownHistogram(frames: List<Frame>): HistogramFields? =
    joinHistograms(frames.mapNotNull(::histogramFieldsOf))

private fun PanelField.hasNumber() =
    (field.column as? Column.Numbers)?.run { values.any { it?.isFinite() == true } } == true

private fun HistogramContent.toOptions() =
    HistogramOptions(
        bucketSize = bucketSize,
        bucketOffset = bucketOffset,
        bucketCount = bucketCount,
        isCombined = isCombined,
    )

private fun modelOf(
    histogram: HistogramFields,
    sources: List<PanelField>?,
    region: Region,
): HistogramModel? {
    val display = histogram.limitDisplay(region)
    val buckets = histogram.buckets(display) ?: return null
    val counted = histogram.counts.map { it.copy(options = it.options.forCounts()) }
    val counts =
        counted.map { count ->
            val values = (count.column as Column.Numbers).values
            count.copy(column = Column.Numbers(buckets.rows.map(values::get)))
        }
    val limits = listOf(histogram.xMin, histogram.xMax)
    val table = Frame(refId = "", name = null, fields = limits + counted)
    val starts = Field(name = "", labels = emptyMap(), displayName = null, column = Column.Times(buckets.starts))
    val frame = Frame(refId = "", name = null, fields = listOf(starts) + counts)
    val fields =
        counts.mapIndexed { index, count ->
            PanelField(
                field = count,
                frame = frame,
                name =
                    sources?.run { get(index).name }
                        ?: fieldName(field = count, frame = frame, allFrames = listOf(frame), options = count.options),
                index = index,
                display = FieldDisplay(options = count.options, range = count.range(), region = region),
            )
        }
    return HistogramModel(
        bars = timeSeriesModel(fields, buckets.window),
        buckets = buckets,
        counts = table.linkFields(region).drop(limits.size),
        limitDisplay = display,
        sources = sources,
    )
}

private fun HistogramFields.limitDisplay(region: Region): FieldDisplay {
    val options = listOf(xMin, xMax).map { it.options }.run { firstOrNull { it.unit != null } ?: first() }
    return FieldDisplay(options = options, range = Bounds(min = 0.0, max = 1.0), region = region)
}

private fun HistogramFields.buckets(display: FieldDisplay): HistogramBuckets? {
    val names = listOf(xMin, xMax).mapNotNull { (it.column as? Column.Texts)?.values }
    return if (names.size == 2) {
        val (low, high) = names.map { column -> column.map { display.show(CellValue.Text(it.orEmpty())).text } }
        histogramBuckets(limitsOf(low.zip(high)))
    } else {
        val (low, high) = listOf(xMin, xMax).map { (it.column as? Column.Numbers)?.values.orEmpty() }
        val limits = HistogramLimits(low.zip(high)) { display.show(CellValue.Number(it)).text }
        val options = counts.firstOrNull()?.options
        histogramBuckets(limits, min = options?.min, max = options?.max)
    }
}

// The limits and the unit of the dashboard are those of the values, and not those of the counts.
private fun FieldOptions.forCounts(): FieldOptions =
    copy(
        unit = unit.takeIf { it == COUNT_UNIT },
        min = null,
        max = null,
        graph =
            (graph ?: GraphStyle()).copy(
                drawing = GraphStyle.Drawing.BARS,
                points = GraphStyle.Points.NEVER,
                axis = GraphStyle.Axis(softMin = 0.0),
            ),
    )

private fun Field.range(): Bounds {
    val highest = (column as Column.Numbers).values.maxOfOrNull { it ?: 0.0 } ?: 0.0
    return Bounds(min = 0.0, max = if (highest > 0) highest else 1.0)
}
