package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rowsAt

internal typealias FieldTest = (field: Field, frame: Frame) -> Boolean

/**
 * One frame with all rows of the [frames], joined by the first field for which [isKey] is true. Without [isKey], the
 * first time field joins them. A frame without a key is left out, but an inner join then has no rows at all. The
 * result has no name and no reference. It is null if there are no frames.
 *
 * A missing value and the gap that the join makes are the same here, so the upstream modes for them do not exist.
 *
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun joinFrames(
    frames: List<Frame>,
    isKey: FieldTest? = null,
    isKept: FieldTest = { _, _ -> true },
    mode: JoinMode = JoinMode.OUTER,
): Frame? {
    val test = isKey ?: bestKey(frames)
    val single = frames.singleOrNull()
    return when {
        frames.isEmpty() -> {
            null
        }

        single != null -> {
            joinedAlone(frame = single, isKey = test, isKept = isKept, mode = mode)
        }

        else -> {
            val tables = frames.mapNotNull { JoinTable.from(it, test, isKept) }
            if (tables.size < frames.size && mode == JoinMode.INNER) withoutRows(tables) else joined(tables, mode)
        }
    }
}

private fun bestKey(frames: List<Frame>): FieldTest {
    val first = frames.firstOrNull()?.fields.orEmpty()
    val numberName = first.firstOrNull { it.column is Column.Numbers }?.name.takeIf { frames.size == 1 }
    return if (first.any { it.column is Column.Times }) {
        { field, _ -> field.column is Column.Times }
    } else {
        { field, _ -> field.name == numberName }
    }
}

private fun joinedAlone(
    frame: Frame,
    isKey: FieldTest,
    isKept: FieldTest,
    mode: JoinMode,
): Frame {
    val key = frame.fields.firstOrNull { isKey(it, frame) }
    return if (key == null && mode == JoinMode.INNER) {
        Frame(refId = "", name = null, fields = emptyList())
    } else {
        val kept = frame.copy(fields = frame.fields.filter { it === key || isKept(it, frame) })
        if (key == null) kept else kept.sortedIfNeeded(key.column)
    }
}

private fun withoutRows(tables: List<JoinTable>): Frame {
    val fields = listOfNotNull(tables.firstOrNull()?.key) + tables.flatMap { it.values }
    return Frame(refId = "", name = null, fields = fields).rowsAt(IntArray(0))
}

private fun joined(
    tables: List<JoinTable>,
    mode: JoinMode,
): Frame {
    if (tables.isEmpty()) return withoutRows(tables)
    val columns = 1 + tables.sumOf { it.values.size }
    val keys = tables.map { it.key.column }
    val rows =
        when (mode) {
            JoinMode.OUTER -> alignedRows(keys, columns)
            JoinMode.INNER -> matchedRows(keys, columns, isOuter = false)
            JoinMode.OUTER_TABULAR -> matchedRows(keys, columns, isOuter = true)
        }
    val key = tables.first().key.copy(column = rows.key)
    val values =
        tables.zip(rows.sources).flatMap { (table, sources) ->
            table.values.map { it.copy(column = it.column.rowsAt(sources)) }
        }
    return Frame(refId = "", name = null, fields = listOf(key) + values)
}
