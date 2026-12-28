package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.countBefore
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent

// Each point is a circle of its own, and more of them are not readable on a phone.
private const val MOST_POINTS = 20_000

internal class XyChart(
    val series: List<XyPoints>,
    val axis: XyAxis,
) {
    /** All drawn points from left to right, each with the place of its series. */
    val ordered: List<Pair<Int, XyPoint>> =
        series
            .flatMapIndexed { index, points -> points.points.map { index to it } }
            .sortedBy { (_, point) -> point.place }

    val colors: Set<ChartColor> =
        series.flatMapTo(mutableSetOf()) { points -> points.points.map { it.color } + points.series.ownColor }

    val total: Int = series.sumOf { it.total }

    /** The places in [ordered] of the points in a [window] of the axis. */
    fun pointsIn(window: LongRange): LongRange {
        val first = ordered.countBefore { (_, point) -> point.place < window.first }
        val end = ordered.countBefore { (_, point) -> point.place <= window.last }
        return first.toLong() until end.toLong()
    }
}

/** Null if the result has no series for the panel. */
internal fun xyChartOf(
    fields: List<PanelField>,
    content: XyChartContent,
    region: Region,
): XyChart? {
    val series = xySeriesOf(fields, content)
    if (series.isEmpty()) return null
    val axis = xyAxisOf(series, region)
    val sizes = commonRange(series.mapNotNull { it.size })
    val colors = commonRange(series.mapNotNull { it.color })
    val rows = series.map { it.rowsOn(axis) }
    val distance = (rows.sumOf { it.size } + MOST_POINTS - 1) / MOST_POINTS
    return XyChart(
        axis = axis,
        series =
            series.zip(rows) { single, all ->
                val drawn = all.indices.step(maxOf(a = 1, b = distance)).map(all::get)
                val points = PointLook(single, sizes, colors).pointsOf(drawn, axis)
                XyPoints(
                    series = single,
                    style = single.y.options.toXyStyle(),
                    points = points,
                    total = all.size,
                    extents = listOf(single.x, single.y).map { field -> field.extentOf(all.map(field::numberAt)) },
                    line = single.lineOf(points, title = verticalTitle(single, series)),
                )
            },
    )
}

internal fun PanelField.numberAt(row: Int): Double? =
    when (val column = field.column) {
        is Column.Numbers -> column.values.getOrNull(row)
        is Column.Times -> column.epochMilliseconds.getOrNull(row)?.toDouble()
        is Column.Booleans, is Column.Texts, is Column.Nested -> null
    }

private fun XySeries.rowsOn(axis: XyAxis): IntArray {
    val rows = IntArray(y.field.column.size)
    var count = 0
    rows.indices.forEach { row ->
        val hasPlace = x.numberAt(row)?.let(axis::placeOf) != null
        if (hasPlace && y.numberAt(row)?.isFinite() == true) rows[count++] = row
    }
    return rows.copyOf(count)
}

private fun commonRange(fields: List<PanelField>): Bounds? {
    val numbers =
        fields.withoutRepeats().flatMap { field ->
            (field.field.column as? Column.Numbers)
                ?.run { values.mapNotNull { it?.takeIf(Double::isFinite) } }
                .orEmpty()
        }
    return if (numbers.isEmpty()) null else Bounds(min = numbers.min(), max = numbers.max())
}

private fun XySeries.lineOf(
    points: List<XyPoint>,
    title: String?,
): ChartSeries {
    val key = axisKeyOf(y.options, isPercentStacked = false)
    return ChartSeries(
        field = y,
        color = ownColor,
        style = SeriesStyle(),
        axis = key.copy(style = key.style.copy(label = title)),
        samples = points.map { TimedValue(it.place, it.value) },
        extents = points.map { TimedValue(it.place, Extent(base = it.value, top = it.value)) },
    )
}

private fun verticalTitle(
    single: XySeries,
    all: List<XySeries>,
): String? = single.y.options.axis.label ?: commonTitle(all.map { it.y.name })

/** The name that all fields have, or the words that they have in common. */
internal fun commonTitle(names: List<String>): String? =
    (names.distinct().singleOrNull() ?: commonWordsOf(names)).ifEmpty { null }
