package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.percentChange
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.shownText
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.timelineRows
import org.dr460nf1r3.dragoneye.core.chart.data.times
import org.dr460nf1r3.dragoneye.core.chart.data.windowOf
import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.PercentChangeColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import java.time.ZoneId
import java.util.Locale

/** What a screen reader says about the [panel]. Tables and texts have no series, because their content is text. */
public fun chartDescription(
    panel: Panel,
    data: PanelData,
    locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault(),
): ChartDescription {
    val region = Region(locale, zone)
    val fields = panelFields(panel, data, region)
    val series =
        when (val content = panel.content) {
            is PanelContent.TimeSeries -> {
                timeSeriesModel(fields, window = null).series.map {
                    describe(it.field, it.samples)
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
                describeStates(fields, content, region)
            }

            is PanelContent.Table, is PanelContent.Text, is PanelContent.Unsupported -> {
                emptyList()
            }
        }
    return ChartDescription(title = panel.title, series = series)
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
            .copy(name = value.name)
    }

private fun describeStates(
    fields: List<PanelField>,
    content: PanelContent.StateTimeline,
    region: Region,
): List<ChartDescription.Series> {
    val times =
        fields.flatMap { field ->
            field.frame
                .times()
                .orEmpty()
                .filterNotNull()
        }
    val window = windowOf(range = null, times = times)
    return timelineRows(
        fields = fields,
        window = window,
        isMergingEqualValues = content.isMergingEqualValues,
        region = region,
    ).map { row ->
        ChartDescription.Series(
            name = row.field.name,
            last =
                row.spans
                    .lastOrNull()
                    ?.run { value.text }
                    .orEmpty(),
            lowest = null,
            highest = null,
        )
    }
}
