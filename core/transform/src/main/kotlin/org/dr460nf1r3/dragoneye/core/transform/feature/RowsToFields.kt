package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Makes a field of each row. The other fields of the row are its options and its labels.
 * Ported from public/app/features/transformers/rowsToFields/rowsToFields.ts and
 * public/app/features/transformers/fieldToConfigMapping/fieldToConfigMapping.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val ROWS_TO_FIELDS: StepReader =
    stepWith<RowsToFieldsOptions> { frames, _ -> frames.map { rowsToFields(it, mappings) } }

private fun rowsToFields(
    frame: Frame,
    mappings: List<FieldMapping>,
): Frame {
    val fields = MappedField.allOf(frame, mappings)
    val name = fields.chosen(NAME_KEY, mappings) { it is Column.Texts }
    val value = fields.chosen(VALUE_KEY, mappings) { it is Column.Numbers }
    if (name == null || value == null) return frame
    val labels = fields.filter { it.handler == null || it.handler.key == LABEL_KEY } - setOf(name, value)
    checkSize(rows = 1, columns = name.field.column.size)
    val rows =
        List(name.field.column.size) { row ->
            Field(
                name = name.textAt(row) ?: "null",
                labels = name.field.labels + labels.labelsAt(row),
                displayName = null,
                column = columnOf(listOf(value.field.column.cellAt(row)), value.field.column.type),
                options = fields.optionsFrom { it.field.column.cellAt(row) },
            )
        }
    return Frame(refId = "rowsToFields-${frame.refId}", name = null, fields = rows)
}

private fun List<MappedField>.chosen(
    key: String,
    mappings: List<FieldMapping>,
    isFitting: (Column) -> Boolean,
): MappedField? {
    val isAutomatic = mappings.none { it.handlerKey == key }
    return lastOrNull { it.handler?.key == key }
        ?: firstOrNull { isAutomatic && it.isFree && isFitting(it.field.column) }
}

private fun MappedField.textAt(row: Int): String? =
    field.column
        .cellAt(row)
        .plainText()

private fun List<MappedField>.labelsAt(row: Int): Map<String, String> =
    mapNotNull { field -> field.textAt(row)?.let { field.name to it } }.toMap()
