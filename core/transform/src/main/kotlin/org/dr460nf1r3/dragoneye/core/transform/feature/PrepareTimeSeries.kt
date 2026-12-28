package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame.Type
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.standard.joinFrames
import org.dr460nf1r3.dragoneye.core.transform.stepWith
import org.dr460nf1r3.dragoneye.core.transform.texts

/**
 * Gives all series the same form: one frame, a long frame for each input, or a frame for each series.
 * Ported from public/app/features/transformers/prepareTimeSeries/prepareTimeSeries.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val PREPARE_TIME_SERIES: StepReader =
    stepWith<PrepareTimeSeriesOptions> { frames, _ ->
        when (format) {
            "multi", "many" -> multiSeries(frames)
            "long" -> frames.mapNotNull { LongSeries.from(it)?.frame }
            else -> wideSeries(frames)
        }
    }

private fun wideSeries(frames: List<Frame>): List<Frame> {
    val series =
        frames.flatMap { frame ->
            if (frame.type == Type.TIME_SERIES_LONG) partitioned(frame) { it.column is Column.Texts } else listOf(frame)
        }
    val joined = joinFrames(series, isKey = { field, _ -> field.column is Column.Times })
    return listOfNotNull(joined?.run { copy(fields = fields.withTimeFirst(), type = Type.TIME_SERIES_WIDE) })
}

private fun List<Field>.withTimeFirst(): List<Field> {
    val time = find { it.column is Column.Times }
    return listOfNotNull(time) + filter { it !== time }
}

private fun multiSeries(frames: List<Frame>): List<Frame> {
    val series =
        frames.mapNotNull(LongSeries::from).flatMap { long ->
            long.frame.fields
                .filter { it.column is Column.Numbers }
                .map { long to it }
        }
    checkSize(rows = series.sumOf { (long, field) -> long.rowsOf(field.name).size.toLong() }, columns = 1)
    val multi = series.flatMap { (long, field) -> seriesOf(long, field) }
    checkSize(rows = 1, columns = multi.size)
    return multi
}

private fun seriesOf(
    long: LongSeries,
    field: Field,
): List<Frame> {
    val time = long.frame.fields.first()
    val factors = long.frame.fields.filter { it.column is Column.Texts }
    val series = long.frame.copy(fields = listOf(time, field), type = Type.TIME_SERIES_MULTI)
    if (factors.isEmpty()) return listOf(series)
    val texts = factors.map { it.name to it.column.texts() }
    val times = (time.column as? Column.Times)?.epochMilliseconds.orEmpty()
    val rows = long.rowsOf(field.name).filter { times[it] != null }
    return rows.groupBy { row -> texts.map { it.second[row] } }.values.map { group ->
        val labels = texts.mapNotNull { (name, values) -> values[group.first()]?.let { name to it } }.toMap()
        series.copy(fields = listOf(time, field.copy(labels = labels))).rowsAt(group.toIntArray())
    }
}
