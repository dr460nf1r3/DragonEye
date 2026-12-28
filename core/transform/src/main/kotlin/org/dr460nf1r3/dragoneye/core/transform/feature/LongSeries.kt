package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed

/**
 * The [frame] has a row for each time and each set of labels. The number of [sets] is the distance between two rows of
 * the same set. A field that a set does not have is in [absent] with the places of these sets, because its missing
 * values are not gaps of a series.
 *
 * Ported from public/app/features/transformers/prepareTimeSeries/prepareTimeSeries.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class LongSeries private constructor(
    val frame: Frame,
    val sets: Int,
    private val absent: Map<String, Set<Int>>,
) {
    /** The rows that have a place for the values of the field with this [name]. */
    fun rowsOf(name: String): List<Int> {
        val missing = absent[name].orEmpty()
        return (0..<frame.rows).filter { it % sets !in missing }
    }

    companion object {
        /** Null if the frame has no time. */
        fun from(frame: Frame): LongSeries? {
            val time = frame.fields.find { it.column is Column.Times } ?: return null
            val parts = WideParts.from(frame, time)
            val rows = rowOrder(time)
            val sets = parts.sets.size
            checkSize(rows = rows.size.toLong() * sets, columns = 1 + parts.valueNames.size + parts.factorNames.size)
            val places = IntArray(rows.size * sets) { rows[it / sets] }
            val values = parts.valueNames.map { name -> fieldNamed(name, parts.values(name, places)) }
            val factors = parts.factorNames.map { name -> fieldNamed(name, Column.Texts(parts.factors(name, places))) }
            val fields = listOf(fieldNamed(time.name, time.column.rowsAt(places))) + values + factors
            return LongSeries(
                frame = frame.copy(fields = fields, type = Frame.Type.TIME_SERIES_LONG),
                sets = sets,
                absent = parts.valueNames.associateWith(parts::setsWithout),
            )
        }

        private fun rowOrder(time: Field): List<Int> {
            val times = (time.column as? Column.Times)?.epochMilliseconds.orEmpty()
            return times.indices.sortedBy { times[it] ?: 0 }
        }
    }
}
