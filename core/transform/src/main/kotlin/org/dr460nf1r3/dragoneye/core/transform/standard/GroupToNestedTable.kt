package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * One row for each group with the results of the calculations, and a table with the rows of the group in its last cell.
 * Ported from packages/grafana-data/src/transformations/transformers/groupToNestedTable.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
internal val GROUP_TO_NESTED_TABLE =
    stepWith<NestedTableOptions> { frames, _ ->
        val matched = matchedRules()
        if (matched.any { it.isGroup }) frames.mapNotNull { nested(it, frames, matched) } else frames
    }

private fun nested(
    frame: Frame,
    frames: List<Frame>,
    rules: List<NestedTableOptions.MatchedRule>,
): Frame? {
    val fields = frame.fields.map { field -> field to rules.find { it.matcher.matches(field, frame, frames) } }
    val keys = fields.filter { (_, rule) -> rule?.isGroup == true }.map { (field, _) -> field }
    if (keys.isEmpty()) return null
    val groups = groupsOf(keys, frame.rows)
    val results =
        fields.flatMap { (field, rule) ->
            field.calculated(
                name = field.nameWithoutFrame,
                calculations = rule?.calculations.orEmpty(),
                groups = groups,
            )
        }
    val inner =
        fields
            .filter { (_, rule) -> rule?.isInRows != false }
            .map { (field, _) -> field.copy(labels = emptyMap(), displayName = null) }
    val tables = groups.map { rows -> listOf(Frame(refId = frame.refId, name = null, fields = inner).rowsAt(rows)) }
    return Frame(
        refId = frame.refId,
        name = null,
        fields = keysOf(keys, groups) + results + fieldNamed(ROW_TABLES, Column.Nested(tables)),
    )
}
