package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class Transpose(
    val firstFieldName: String = "",
    val restFieldsName: String = "",
    val emptyValue: SpecialValue = SpecialValue.EMPTY,
)

/**
 * Turns each row into a column. A first column of texts or times becomes the labels of the new columns. A frame
 * without fields stays as it is, and upstream fails there.
 * Ported from packages/grafana-data/src/transformations/transformers/transpose.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val TRANSPOSE =
    stepWith<Transpose> { frames, _ ->
        frames.map { frame -> if (frame.fields.isEmpty()) frame else transposed(frame, frames) }
    }

private fun Transpose.transposed(
    frame: Frame,
    frames: List<Frame>,
): Frame {
    val first = frame.fields.first()
    val hasHeaders = first.column is Column.Texts || first.column is Column.Times
    val fields = if (hasHeaders) frame.fields.drop(1) else frame.fields
    checkSize(rows = fields.size.toLong(), columns = first.column.size + 1)
    val names = Column.Texts(fields.map { sourceName(it, frame, frames) })
    val type = fields.map { it.column.type }.distinct().singleOrNull() ?: ColumnType.STRING
    val columns =
        List(first.column.size) { row ->
            val label = if (hasHeaders) first.name to (textAt(first, row) ?: "null") else "row" to "${row + 1}"
            fieldNamed(restFieldsName.ifEmpty { VALUE_NAME }, rowOf(fields, row, type)).copy(labels = mapOf(label))
        }
    return frame.copy(
        refId = "transpose-${frame.refId}",
        fields = listOf(fieldNamed(firstFieldName.ifEmpty { "Field" }, names)) + columns,
    )
}

private fun Transpose.rowOf(
    fields: List<Field>,
    row: Int,
    type: ColumnType,
): Column =
    if (type == ColumnType.STRING) {
        Column.Texts(fields.map { textAt(it, row) })
    } else {
        columnOf(fields.map { it.column.cellAt(row) }, type)
    }

private fun Transpose.textAt(
    field: Field,
    row: Int,
): String? = field.column.cellAt(row).plainText() ?: emptyValue.text
