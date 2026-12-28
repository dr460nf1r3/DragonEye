package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.isDateUnit
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.format.timeLabel
import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import java.time.Duration

private const val MEASURED_NAMES = 5
private const val CUT = "\u2026"

// A calendar has longer months, but these are the units of Grafana.
private val MONTH = Duration.ofDays(28)
private val YEAR = Duration.ofDays(365)

/** The categories of a bar chart. A label is the short form of a text. */
internal data class CategoryNames(
    val texts: List<String>,
    val labels: List<String>,
    /** Times go on, so the last ones are more important than the first ones. */
    val isTime: Boolean,
    /** The number of categories that the chart leaves out. */
    val more: Int,
    /** The settings of the field that has the categories. */
    private val axis: GraphStyle.Axis?,
) {
    val count: Int get() = texts.size

    /** Whether the axis has neither names nor a title. */
    val isHidden: Boolean get() = axis?.placement == Placement.HIDDEN
    val title: String? get() = axis?.label?.takeUnless { isHidden || it.isEmpty() }

    /** The number of lines below upright bars, for the names and the title. */
    val axisLines: Int
        get() =
            when {
                isHidden -> 0
                title == null -> 1
                else -> 2
            }

    /** One of them is the widest label. A measurement of each of a thousand is slow. */
    val longest: List<String> = labels.sortedByDescending(String::length).take(MEASURED_NAMES)
}

/** Ported from formatShortValue in public/app/plugins/panel/barchart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun categoryNames(
    field: PanelField,
    rows: CategoryRows,
    longest: Int?,
    region: Region,
): CategoryNames {
    val cells = List(rows.count) { rows.cellAt(field, it) }
    val texts = cells.map { field.display.show(it).text }
    val times = cells.filterIsInstance<CellValue.Time>().map { it.epochMilliseconds }
    val hasShortTimes = times.size > 1 && times.size == cells.size && !isDateUnit(field.options.unit.orEmpty())
    val length = longest?.coerceAtLeast(0) ?: Int.MAX_VALUE
    val labels = if (hasShortTimes) shortTimes(times, region) else texts
    return CategoryNames(
        texts = texts,
        labels = labels.map { if (it.length <= length) it else it.take(length) + CUT },
        isTime = times.isNotEmpty(),
        more = rows.total - rows.count,
        axis = field.options.graph?.axis,
    )
}

private fun shortTimes(
    times: List<Long>,
    region: Region,
): List<String> {
    val step = times.zipWithNext { time, next -> next - time }.filter { it > 0 }.minOrNull() ?: 0
    val detail = categoryTimeDetail(Duration.ofMillis(step))
    return times.map { timeLabel(it, detail, region) }
}

/** Ported from xValues in public/app/plugins/panel/barchart/bars.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun categoryTimeDetail(step: Duration): TimeDetail =
    when {
        step < Duration.ofSeconds(1) -> TimeDetail.MILLISECOND
        step < Duration.ofMinutes(1) -> TimeDetail.SECOND
        step < Duration.ofHours(1) -> TimeDetail.MINUTE
        step < Duration.ofDays(1) -> TimeDetail.HOUR
        step < MONTH -> TimeDetail.DAY
        step < YEAR -> TimeDetail.MONTH
        else -> TimeDetail.YEAR
    }
