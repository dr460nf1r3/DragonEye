package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.texts

/**
 * What the fields of a wide frame mean for a long one. Each of the [sets] has the fields with the same labels.
 * Ported from public/app/features/transformers/prepareTimeSeries/prepareTimeSeries.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class WideParts private constructor(
    val sets: List<List<Field>>,
    private val textFields: Map<String, Field>,
) {
    val valueNames: List<String> = sets.flatMapTo(sortedSetOf()) { set -> set.map { it.name } }.toList()

    val factorNames: List<String> =
        sets.flatMapTo(textFields.keys.toSortedSet()) { it.first().labels.keys }.toList()

    fun setsWithout(name: String): Set<Int> = sets.indices.filterTo(mutableSetOf()) { sets[it].fieldOf(name) == null }

    /** The values of the row [places], which has all sets for a row before it goes on to the next one. */
    fun values(
        name: String,
        places: IntArray,
    ): Column {
        val fields = sets.map { it.fieldOf(name) }
        val columns = fields.mapNotNull { it?.column }
        val height = columns.first().size
        val starts = fields.runningFold(0) { start, field -> if (field == null) start else start + height }
        val rows =
            IntArray(places.size) { index ->
                val set = index % fields.size
                if (fields[set] == null) -1 else starts[set] + places[index]
            }
        return stacked(columns).rowsAt(rows)
    }

    /** The label of the set wins over the text field with the same name. */
    fun factors(
        name: String,
        places: IntArray,
    ): List<String?> {
        val texts = textFields[name]?.run { column.texts() }.orEmpty()
        val labels = sets.map { it.first().labels[name] }
        return places.mapIndexed { index, row -> labels[index % sets.size] ?: texts.getOrNull(row) }
    }

    private fun List<Field>.fieldOf(name: String): Field? = lastOrNull { it.name == name }

    companion object {
        fun from(
            frame: Frame,
            time: Field,
        ): WideParts {
            val (texts, values) = frame.fields.filter { it !== time }.partition(::isFactor)
            val types = values.groupBy { it.name }.mapValues { (_, fields) -> fields.first().column.type }
            return WideParts(
                sets =
                    values
                        .filter { it.column.type == types[it.name] }
                        .groupBy(::labelText)
                        .toSortedMap()
                        .values
                        .toList(),
                textFields = texts.reversed().associateBy { it.name },
            )
        }

        private fun isFactor(field: Field) = field.column is Column.Texts || field.column is Column.Booleans

        private fun labelText(field: Field): String =
            if (field.labels.isEmpty()) {
                ""
            } else {
                JsonObject(field.labels.mapValues { JsonPrimitive(it.value) })
                    .toString()
            }
    }
}
