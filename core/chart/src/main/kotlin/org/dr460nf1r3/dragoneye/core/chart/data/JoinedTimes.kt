package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.util.IdentityHashMap

/** Several frames in which each time is a category. The first field of times of a frame is its key. */
internal class JoinedTimes private constructor(
    private val times: LongArray,
    private val keys: Map<Frame, Column.Times>,
    private val rows: Map<Frame, IntArray>,
) {
    val count: Int get() = times.size

    fun timeOf(category: Int): Long = times[category]

    fun isKey(field: PanelField): Boolean = keys[field.frame] === field.field.column

    /** [NO_ROW] if the [frame] does not have the time of the [category]. */
    fun rowOf(
        frame: Frame,
        category: Int,
    ): Int = rows.getValue(frame)[category]

    companion object {
        /**
         * If all frames have the same times, each row is a category. Otherwise a time is one category, which has the
         * last of its rows. A row without a time has no place in the chart.
         * Ported from join in packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of
         * Grafana 13.4.0 (Apache-2.0).
         */
        fun from(fields: List<PanelField>): JoinedTimes {
            val keys = IdentityHashMap<Frame, Column.Times>()
            fields.forEach { field -> (field.field.column as? Column.Times)?.let { keys.putIfAbsent(field.frame, it) } }
            val first = keys.values.first().epochMilliseconds
            return if (keys.values.all { it.epochMilliseconds == first }) {
                val order = first.indices.filter { first[it] != null }.sortedBy { first[it] }
                val rows = order.toIntArray()
                JoinedTimes(
                    times = order.mapNotNull(first::get).toLongArray(),
                    keys = keys,
                    rows = keys.mapValuesTo(IdentityHashMap()) { rows },
                )
            } else {
                val times = distinctTimes(keys.values)
                val rows = keys.mapValuesTo(IdentityHashMap()) { (_, own) -> rowsAt(times, own.epochMilliseconds) }
                JoinedTimes(times = times, keys = keys, rows = rows)
            }
        }
    }
}

private fun distinctTimes(columns: Collection<Column.Times>): LongArray =
    columns
        .asSequence()
        .flatMap { it.epochMilliseconds.asSequence().filterNotNull() }
        .distinct()
        .sorted()
        .toList()
        .toLongArray()

private fun rowsAt(
    times: LongArray,
    own: List<Long?>,
): IntArray {
    val rows = IntArray(times.size) { NO_ROW }
    own.forEachIndexed { row, time ->
        val place = if (time == null) NO_ROW else times.binarySearch(time)
        if (place >= 0) rows[place] = row
    }
    return rows
}
