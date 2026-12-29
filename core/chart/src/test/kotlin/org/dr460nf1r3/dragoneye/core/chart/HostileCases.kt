package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Buckets
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val HUGE = 1.5e308
private const val TINY = 5e-324

// A wide range of numbers is as hostile as a wrong number.
private val NUMBERS =
    listOf(
        listOf(Double.NaN, 1.0, 2.0, 3.0),
        listOf(Double.POSITIVE_INFINITY, 1.0, 2.0, 3.0),
        listOf(Double.NEGATIVE_INFINITY, 1.0, 2.0, 3.0),
        listOf(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NaN, null),
        listOf(-0.0, 0.0, -0.0, 0.0),
        listOf(HUGE, 1.0, 2.0, 3.0),
        listOf(HUGE, -HUGE, HUGE, -HUGE),
        listOf(HUGE, HUGE, HUGE, HUGE),
        listOf(Double.MAX_VALUE, -Double.MAX_VALUE, 0.0, 1.0),
        listOf(TINY, TINY, TINY, TINY),
        listOf(TINY, HUGE, 1.0, 0.0),
        listOf(1e13, 0.1, 0.1, 0.1),
        listOf(1e13, 1e13, 1e13, 1e13),
        listOf(1e15, 1e15 + 1, -1e15, 1e-15),
    )

private val EXTREMES = listOf(-HUGE, -1.0, -TINY, 0.0, TINY, 1e-300, 1e13, HUGE)
private val COUNTS = listOf(Int.MIN_VALUE, -1, 0, 1, 2_000_000_000, Int.MAX_VALUE)
private val SCALES =
    listOf(2, 10).map(Scale::Logarithmic) +
        listOf(-1.0, 0.0, TINY, HUGE).map { Scale.SymmetricLogarithmic(base = 10, linearThreshold = it) }

internal fun hostileFrame(
    values: List<Double?> = listOf(1.0, 2.0, 3.0, 4.0),
    times: List<Long?> = List(values.size) { SAMPLE_START.toEpochMilli() + it * 60_000L },
): Frame {
    val columns = listOf("value", "open", "high", "low", "close", "volume")
    return Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                sampleField("Time", Column.Times(times)),
                sampleField("Line", Column.Texts(List(values.size) { "text $it" })),
            ) + columns.mapIndexed { index, name -> sampleField(name, Column.Numbers(values.rotatedBy(index))) },
    )
}

/** Each number in each scale, because a logarithm has its own limits. */
internal fun hostileValues(): List<HostileCase> =
    NUMBERS.flatMap { numbers ->
        val frames = listOf(hostileFrame(numbers))
        listOf(HostileCase("$numbers", frames)) +
            SCALES.map { HostileCase("$numbers on $it", frames, FieldOptions(graph = styleOf(it))) } +
            Stacking.Mode.entries.map { mode ->
                val style = GraphStyle(stacking = Stacking(mode, "A"), fillOpacity = 50)
                HostileCase("$numbers stacked as $mode", frames, FieldOptions(graph = style))
            }
    }

internal fun hostileTimes(): List<HostileCase> =
    listOf(
        listOf(Long.MIN_VALUE, 0L, 1L, Long.MAX_VALUE),
        listOf(Long.MIN_VALUE, Long.MIN_VALUE + 1, Long.MIN_VALUE + 2, null),
        listOf(Long.MAX_VALUE - 1, Long.MAX_VALUE, null, Long.MAX_VALUE),
        listOf(0L, 9_200_000_000_000_000_000, 9_200_000_000_000_000_001, 1L),
        listOf(0L, 0L, 0L, 0L),
        listOf<Long?>(null, null, null, null),
    ).flatMap { times ->
        val frames = listOf(hostileFrame(times = times))
        listOf(true, false).map { HostileCase("$times, range: $it", frames, hasRange = it) }
    }

internal fun hostileSettings(): List<HostileCase> =
    (
        COUNTS.map { FieldOptions(decimals = it) } +
            COUNTS.map { FieldOptions(decimals = it, unit = "bytes") } +
            EXTREMES.map { FieldOptions(min = it) } +
            EXTREMES.map { FieldOptions(max = it) } +
            EXTREMES.map { FieldOptions(min = -it, max = it) } +
            EXTREMES.map { FieldOptions(min = it, max = it) } +
            EXTREMES.flatMap { limit ->
                Thresholds.Mode.entries.map { FieldOptions(thresholds = thresholdsAt(limit, it)) }
            } +
            EXTREMES.map { size ->
                val line = PointStyle.Line(listOf(size, size))
                FieldOptions(
                    points = PointStyle(diameter = size, smallest = size, largest = -size, line = line),
                )
            } +
            EXTREMES.flatMap { limit -> SCALES.map { FieldOptions(min = limit, graph = styleOf(it)) } } +
            EXTREMES.flatMap { limit -> SCALES.map { FieldOptions(max = limit, graph = styleOf(it)) } } +
            EXTREMES.map { limit ->
                val axis = GraphStyle.Axis(softMin = -limit, softMax = limit, hasCenteredZero = true)
                FieldOptions(graph = GraphStyle(axis = axis, thresholds = GraphStyle.ThresholdStyle.LINE_AND_AREA))
            } +
            COUNTS.map { FieldOptions(graph = GraphStyle(lineWidth = it, fillOpacity = it)) } +
            COUNTS.map { FieldOptions(cell = CellStyle(width = it, minWidth = it)) } +
            listOf(Long.MIN_VALUE, 0, Long.MAX_VALUE).map { time ->
                FieldOptions(
                    graph = GraphStyle(longestStepMilliseconds = time, gaps = GraphStyle.Gaps.ConnectedBelow(time)),
                )
            }
    ).map { HostileCase("$it", options = it) }

/** The numbers that only one type has. */
internal fun hostileOptions(content: PanelContent): List<HostileCase> =
    when (content) {
        is HistogramContent -> {
            EXTREMES.map { content.copy(bucketSize = it) } +
                EXTREMES.map { content.copy(bucketOffset = it) } +
                COUNTS.map { content.copy(bucketCount = it) }
        }

        is HeatmapContent -> {
            heatmaps(content)
        }

        is BarChartContent -> {
            EXTREMES.map { content.copy(groupWidth = it, barWidth = it, radius = it) } +
                COUNTS.map { content.copy(longestLabel = it, labelDistance = it) }
        }

        is StatusHistoryContent -> {
            EXTREMES.map { content.copy(columnWidth = it, rowHeight = it) } +
                COUNTS.map { content.copy(rowsPerPage = it) }
        }

        is PanelContent.StateTimeline -> {
            EXTREMES.map { content.copy(rowHeight = it) } + COUNTS.map { content.copy(rowsPerPage = it) }
        }

        is PieChartContent -> {
            COUNTS.map { limit ->
                content.copy(
                    legend = PieChartContent.Legend(limit = limit),
                    reduce = reduceWith(isShowingAllValues = true, limit = limit),
                )
            }
        }

        is PanelContent.Stat -> {
            COUNTS.map { content.copy(reduce = reduceWith(isShowingAllValues = true, limit = it)) }
        }

        is PanelContent.BarGauge -> {
            PanelContent.BarGauge.DisplayMode.entries.flatMap { mode ->
                COUNTS.map {
                    content.copy(displayMode = mode, reduce = reduceWith(isShowingAllValues = true, limit = it))
                }
            }
        }

        is PanelContent.Gauge -> {
            EXTREMES.map { content.copy(neutral = it, hasThresholdLabels = true, hasSparkline = true) } +
                COUNTS.map { content.copy(bar = content.bar.copy(segments = it)) }
        }

        is PanelContent.Plot,
        is PanelContent.Diagram,
        is PanelContent.Listing,
        is PanelContent.Table,
        is PanelContent.Text,
        is PanelContent.TimeSeries,
        is PanelContent.Unsupported,
        -> {
            emptyList()
        }
    }.map { HostileCase("$it", content = it) }

private fun heatmaps(content: HeatmapContent): List<HeatmapContent> {
    val sizes = listOf("1e-300", "5e-324", "NaN", "Infinity", "-1", "0", "1e300", "2000000000", "1ms", "")
    val scales = listOf(Scale.Linear) + SCALES
    val buckets = sizes.flatMap { listOf(Buckets(it), Buckets(it, isCount = true)) }
    val calculated =
        scales.flatMap { scale ->
            buckets.map { HeatmapContent.Calculation(values = it, scale = scale) } +
                buckets.map { HeatmapContent.Calculation(time = it, scale = scale) }
        }
    return calculated.map { content.copy(calculation = it) } +
        EXTREMES.map { content.copy(axis = HeatmapContent.Axis(min = it)) } +
        EXTREMES.map { content.copy(axis = HeatmapContent.Axis(max = it)) } +
        EXTREMES.map { HeatmapContent.Colors(min = -it, max = it, exponent = it) }.map { content.copy(colors = it) } +
        EXTREMES.map { content.copy(shown = HeatmapContent.Shown(above = it, below = -it)) } +
        COUNTS.map { count ->
            content.copy(
                cellGap = count,
                colors = HeatmapContent.Colors(steps = count),
                shown = HeatmapContent.Shown(decimals = count),
                axis = HeatmapContent.Axis(decimals = count),
            )
        }
}

/** The limits and the counts of buckets that the data source counted, as each of the frames that have them. */
internal fun hostileBuckets(): List<HostileCase> =
    NUMBERS.flatMap { numbers ->
        val counts = sampleField("count", Column.Numbers(numbers))
        val times = hostileFrame(numbers).fields.first()
        val limits = List(numbers.size) { it.toDouble() }
        val ranges = listOf(numbers to limits, limits to numbers, numbers to numbers.rotatedBy(1))
        val frames =
            ranges.flatMap { (low, high) ->
                listOf(
                    frameOf(null, numbersOf("xMin", low), numbersOf("xMax", high), counts),
                    frameOf(
                        Frame.Type.HEATMAP_CELLS,
                        times,
                        numbersOf("yMin", low),
                        numbersOf("yMax", high),
                        counts,
                    ),
                )
            } +
                frameOf(
                    Frame.Type.HEATMAP_ROWS,
                    times,
                    *numbers
                        .mapNotNull { it?.toString() }
                        .toSet()
                        .map { numbersOf(it, numbers) }
                        .toTypedArray(),
                )
        val scale = HeatmapContent.Rows(scale = Scale.Logarithmic(2))
        frames.flatMap { frame ->
            listOf(null, HeatmapContent(rows = scale)).map { content ->
                HostileCase(
                    name = "$numbers as ${frame.type ?: "limits"}, ${content?.rows ?: "histogram"}",
                    frames = listOf(frame),
                    content = content,
                )
            }
        }
    }

private fun frameOf(
    type: Frame.Type?,
    vararg fields: Field,
) = Frame(refId = "A", name = null, fields = fields.toList(), type = type)

private fun numbersOf(
    name: String,
    values: List<Double?>,
) = sampleField(name, Column.Numbers(values))

private fun styleOf(scale: Scale) = GraphStyle(axis = GraphStyle.Axis(scale = scale))

private fun thresholdsAt(
    limit: Double,
    mode: Thresholds.Mode,
) = Thresholds(mode, listOf(Thresholds.Step(null, "green"), Thresholds.Step(limit, "red")))

private fun <T> List<T>.rotatedBy(count: Int): List<T> = drop(count % size) + take(count % size)
