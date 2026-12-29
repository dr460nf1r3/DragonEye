package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.keys
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val COUNT = "count"

/** The options of the transformation `groupBy`, with the name of a field as the key. */
@Serializable
internal data class GroupBy(
    val fields: Map<String, Rule> = emptyMap(),
) {
    @Serializable
    internal data class Rule(
        val aggregations: List<String> = emptyList(),
        val operation: Operation? = null,
    ) {
        /** A field that makes the groups can only count its rows. */
        val calculations: List<String>
            get() =
                when (operation) {
                    Operation.AGGREGATE -> aggregations
                    Operation.GROUP_BY -> aggregations.takeIf { it == listOf(COUNT) }.orEmpty()
                    null -> emptyList()
                }
    }

    @Serializable
    internal enum class Operation {
        @SerialName("aggregate")
        AGGREGATE,

        @SerialName("groupby")
        GROUP_BY,
    }
}

/**
 * One row for each group, with the results of the calculations for its rows. A frame without a field for the groups
 * is left out. A missing value and an empty text are the same group.
 * Ported from packages/grafana-data/src/transformations/transformers/groupBy.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val GROUP_BY =
    stepWith<GroupBy> { frames, _ ->
        val names = fields.filterValues { it.operation == GroupBy.Operation.GROUP_BY }.keys
        if (names.isEmpty()) frames else frames.mapNotNull { grouped(it, Matcher.ByNames(names), frames) }
    }

private fun GroupBy.grouped(
    frame: Frame,
    matcher: Matcher,
    frames: List<Frame>,
): Frame? {
    val keys = frame.fields.filter { matcher.matches(it, frame, frames) }
    val groups = groupsOf(keys, frame.rows)
    val results =
        frame.fields.flatMap { field ->
            val name = if (frames.size == 1) sourceName(field, frame, frames) else field.nameWithoutFrame
            val rule = fields[name] ?: fields[field.name]
            field.calculated(name = name, calculations = rule?.calculations.orEmpty(), groups = groups)
        }
    val all = keysOf(keys, groups) + results
    return if (keys.isEmpty()) null else Frame(refId = frame.refId, name = null, fields = all)
}

/** One field for each of the [calculations], with the result for each group. */
internal fun Field.calculated(
    name: String,
    calculations: List<String>,
    groups: List<IntArray>,
): List<Field> =
    calculations.map { id -> fieldNamed("$name ($id)", reducedColumn(groups.map(column::rowsAt), id, column)) }

internal val Field.nameWithoutFrame: String
    get() =
        options.displayName
            .orEmpty()
            .ifEmpty { name }
            .ifEmpty { VALUE_NAME }

/** The fields that make the groups, with one row for each group. */
internal fun keysOf(
    keys: List<Field>,
    groups: List<IntArray>,
): List<Field> {
    val firstRows = IntArray(groups.size) { groups[it].first() }
    return keys.map { it.copy(labels = emptyMap(), column = it.column.rowsAt(firstRows)) }
}

/** The rows of each group. */
internal fun groupsOf(
    fields: List<Field>,
    rows: Int,
): List<IntArray> {
    val keys = fields.map { it.column.keys }
    return (0..<rows).groupBy { row -> keys.map { it[row] ?: "" } }.values.map(List<Int>::toIntArray)
}
