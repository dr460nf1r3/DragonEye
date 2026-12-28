package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent

/** One series of an XY chart. Each row of its frame is a point with a value of each field. */
internal data class XySeries(
    val name: String,
    val x: PanelField,
    val y: PanelField,
    val size: PanelField?,
    val color: PanelField?,
    /** The other fields of the frame, which only the values of a point show. */
    val rest: List<PanelField>,
    /** The colour of the line, and of the points without a field for their colour. */
    val ownColor: ChartColor,
)

/**
 * The series that the panel finds in the result, with names that say only their difference.
 * Ported from prepSeries in public/app/plugins/panel/xychart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun xySeriesOf(
    fields: List<PanelField>,
    content: XyChartContent,
): List<XySeries> {
    val frames = fields.byFrame()
    val matching = FieldFinder(frames.map { it.first().frame })
    val series =
        content.series.flatMap { options ->
            frames
                .filterIndexed { index, _ -> options.frame == null || options.frame == index }
                .flatMap { columns -> matching.seriesOf(options, columns, content.mapping) }
        }
    val names = withoutCommonWords(series.map { it.name })
    val withPalette = series.filter { it.color == null && it.y.hasPalette }
    return series.zip(names) { single, name ->
        val slot = withPalette.indexOfFirst { it === single }
        single.copy(name = name, ownColor = if (slot < 0) single.ownColor else ChartColor.Slot(slot))
    }
}

// Two frames can be equal, so only the same object is the same frame.
private fun List<PanelField>.byFrame(): List<List<PanelField>> {
    val frames = mutableListOf<MutableList<PanelField>>()
    var frame: Frame? = null
    forEach { field ->
        if (frame !== field.frame) frames += mutableListOf<PanelField>()
        frames.last() += field
        frame = field.frame
    }
    return frames
}

private val PanelField.hasPalette: Boolean get() = ownColor() is ChartColor.Slot

/**
 * The name and the value of each field that the dashboard does not hide for the point in a [row].
 * Ported from XYChartTooltip in public/app/plugins/panel/xychart/XYChartTooltip.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun XySeries.valuesOf(row: Int): List<Pair<String, String>> =
    (listOf(x, y) + (listOfNotNull(size, color) + rest).withoutRepeats().filterNot { it === x || it === y })
        .filterNot { it.isHiddenInTooltip }
        .map { field -> field.name.without(name) to field.display.show(field.field.column.cellAt(row)).text }

// The name of the series is the title above the values.
private fun String.without(series: String): String =
    if (this != series && ' ' in this) replaceFirst(oldValue = series, newValue = "").trim() else this
