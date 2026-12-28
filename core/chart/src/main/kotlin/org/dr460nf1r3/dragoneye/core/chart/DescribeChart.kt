package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.courseIn
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.percentChange
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.shownText
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.timelineModel
import org.dr460nf1r3.dragoneye.core.chart.event.within
import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.format.timeLabel
import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.panel.severity
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.PercentChangeColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.model.serverLine
import java.time.Duration
import java.time.Instant

// The newest changes matter, and a list of all of them is too long to listen to.
private const val MAX_EARLIER_STATES = 3
private val SHORT_WINDOW: Duration = Duration.ofMinutes(10)

/**
 * What a screen reader says about the [panel] in the [window]. Tables, texts and logs have no series, because their
 * content is text.
 */
internal fun chartDescription(
    panel: Panel,
    data: PanelData,
    region: Region,
    window: LongRange? = null,
    events: List<ChartEvent> = emptyList(),
): ChartDescription {
    val fields = panelFields(panel, data, region)
    val series =
        when (val content = panel.content) {
            is PanelContent.TimeSeries -> {
                timeSeriesModel(fields, window = null).series.map {
                    describe(it.field, it.samples).copy(severity = (it.color as? ChartColor.Meaning)?.severity)
                }
            }

            is PanelContent.Stat -> {
                describe(fields, content.reduce, content.percentChange)
            }

            is PanelContent.Gauge -> {
                describe(fields, content.reduce)
            }

            is PanelContent.BarGauge -> {
                describe(fields, content.reduce)
            }

            is PanelContent.StateTimeline -> {
                describeStates(
                    model =
                        timelineModel(
                            fields = fields,
                            window = window,
                            isMergingEqualValues = content.isMergingEqualValues,
                            region = region,
                        ),
                    region = region,
                )
            }

            is PanelContent.Table, is PanelContent.Text, is PanelContent.Logs, is PanelContent.Unsupported -> {
                emptyList()
            }
        }
    val visible = if (window == null || !panel.content.isZoomable) emptyList() else events.within(window)
    return ChartDescription(
        title = panel.title,
        series = series,
        annotations = visible.count { it is ChartEvent.Annotation },
        firing =
            visible
                .asSequence()
                .filterIsInstance<ChartEvent.AlertState>()
                .filter { it.isFiring }
                .map { serverLine(it.name) }
                .distinct()
                .toList(),
    )
}

private fun describe(
    field: PanelField,
    samples: List<TimedValue<Double>>,
    shown: String? = null,
): ChartDescription.Series {
    val values = samples.mapNotNull { it.value }.filterNot(Double::isNaN)
    val texts = listOf(values.lastOrNull(), values.minOrNull(), values.maxOrNull()).map { field.textOf(it) }
    val (last, lowest, highest) = texts
    return ChartDescription.Series(
        name = field.name,
        last = shown ?: last,
        lowest = lowest.takeIf { values.size > 1 },
        highest = highest.takeIf { values.size > 1 },
    )
}

private fun PanelField.textOf(value: Double?): String =
    display.show(value?.let(CellValue::Number) ?: CellValue.Missing).text

private fun describe(
    fields: List<PanelField>,
    options: ReduceOptions,
    percentChange: PercentChangeColor? = null,
): List<ChartDescription.Series> =
    reducedValues(fields, options).map { value: ReducedValue ->
        val change = percentChange?.let { value.percentChange(it) }?.shownText
        describe(value.field, value.samples, shown = listOfNotNull(value.display.text, change).joinToString(" "))
            .copy(name = value.name, severity = value.severity)
    }

private fun describeStates(
    model: TimelineModel,
    region: Region,
): List<ChartDescription.Series> {
    val detail = model.window.clockDetail(region)
    return model.rows.map { row ->
        val course = row.courseIn(model.window)
        val changes =
            course
                .map { ChartDescription.State(text = it.value, from = timeLabel(it.start, detail, region)) }
                .asReversed()
        ChartDescription.Series(
            name = row.field.name,
            last = changes.firstOrNull()?.text.orEmpty(),
            course = if (changes.isEmpty()) null else courseOf(changes),
        )
    }
}

private fun courseOf(changes: List<ChartDescription.State>): ChartDescription.Course {
    val earlier = changes.drop(1)
    return ChartDescription.Course(
        since = if (earlier.isEmpty()) null else changes.first().from,
        earlier = earlier.take(MAX_EARLIER_STATES),
        more = maxOf(a = earlier.size - MAX_EARLIER_STATES, b = 0),
    )
}

// Two changes in the same minute are only different with seconds, and a day is only necessary if there are two.
private fun LongRange.clockDetail(region: Region): TimeDetail {
    val days = listOf(first, last).map { Instant.ofEpochMilli(it).atZone(region.zone).toLocalDate() }
    return when {
        last - first <= SHORT_WINDOW.toMillis() -> TimeDetail.SECOND
        days.distinct().size == 1 -> TimeDetail.MINUTE
        else -> TimeDetail.HOUR
    }
}
