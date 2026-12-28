package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.util.IdentityHashMap

/** Several frames in which each time is a category. */
internal class JoinedTimes private constructor(
    private val times: LongArray,
    private val rows: Map<Frame, IntArray>,
) {
    fun timeOf(category: Int): Long = times[category]

    /** [NO_ROW] if the [frame] does not have the time of the [category]. */
    fun rowOf(
        frame: Frame,
        category: Int,
    ): Int = rows.getValue(frame)[category]

    companion object {
        /** The [times] rise. The first time field of a frame has its times. */
        fun from(
            fields: List<PanelField>,
            times: LongArray,
        ): JoinedTimes {
            val rows = IdentityHashMap<Frame, IntArray>()
            fields.filter { it.field.column is Column.Times }.forEach { field ->
                if (field.frame !in rows) rows[field.frame] = rowsAt(times, field.times())
            }
            return JoinedTimes(times, rows)
        }
    }
}

internal fun rowsAt(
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
