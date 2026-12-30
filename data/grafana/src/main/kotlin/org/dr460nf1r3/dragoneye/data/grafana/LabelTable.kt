package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * Makes one table with a column for each label from the [series] of a Prometheus or a Loki query. In Grafana the web
 * frontend does this for the query format "table", and the overrides of a table panel have the names of these columns.
 * Ported from `transformDFToTable` in `packages/grafana-prometheus/src/result_transformer.ts` of the Prometheus plugin
 * 13.2.5 for Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun labelTable(
    refId: String,
    series: List<Frame>,
    valueName: String,
): Frame {
    val samples = series.flatMap(::samplesOf).sortedBy { it.time }
    val labels = series.flatMap { it.labels().keys.sorted() }.distinct()
    val labelFields = labels.map { label -> field(label, Column.Texts(samples.map { it.labels[label].orEmpty() })) }
    val time = field("Time", Column.Times(samples.map { it.time }))
    val value = field(valueName, Column.Numbers(samples.map { it.value }))
    return Frame(refId, name = null, listOf(time) + labelFields + value)
}

private data class Sample(
    val time: Long?,
    val value: Double?,
    val labels: Map<String, String>,
)

private fun samplesOf(series: Frame): List<Sample> {
    val times =
        series.fields
            .firstNotNullOfOrNull { it.column as? Column.Times }
            ?.epochMilliseconds
            .orEmpty()
    val values =
        series.fields
            .firstNotNullOfOrNull { it.column as? Column.Numbers }
            ?.values
            .orEmpty()
    return times.zip(values) { time, value -> Sample(time, value, series.labels()) }
}

private fun Frame.labels() = fields.last().labels

private fun field(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)
