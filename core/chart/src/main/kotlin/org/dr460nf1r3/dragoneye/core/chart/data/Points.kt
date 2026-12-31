package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * A value that the panel shows, with what its links can use. Null for a field without them, because a touch there has
 * no use. A calculated value has no [row].
 */
internal fun PanelField.pointAt(
    row: Int?,
    shown: DisplayText,
): DataPoint? = pointWith(shown.text) { row to shown }

/** The same for a value whose place needs a search in the result, so only a link that the user opens starts it. */
internal fun PanelField.pointWith(
    text: String,
    find: () -> Pair<Int?, DisplayText>?,
): DataPoint? {
    val links = options.links.orEmpty()
    if (links.isEmpty()) return null
    val place by lazy(find)
    return DataPoint(
        text = text,
        seriesName = name,
        links = links,
        zone = display.zone,
        names = { name, path ->
            place?.let { (row, shown) -> referenced(name = name, path = path, row = row, shown = shown) }
        },
    )
}

internal fun PanelField.shownAt(row: Int): DisplayText = display.show(field.column.cellAt(row))

/** The last row that is not later than the [time], or the last one of all without a time. */
internal fun Frame.rowAt(time: Long?): Int? =
    times()
        ?.asSequence()
        .orEmpty()
        .withIndex()
        .filter { (_, start) -> start != null && (time == null || start <= time) }
        .maxByOrNull { (_, start) -> start ?: Long.MIN_VALUE }
        ?.index

/** The count of the [bar] in the bucket at this [index]. Null without links. */
internal fun HistogramModel.pointAt(
    bar: PanelField,
    index: Int,
): DataPoint? {
    val row = buckets.rows[index]
    return counts[bar.index].copy(name = bar.name).run { pointAt(row, shownAt(row)) }
}
