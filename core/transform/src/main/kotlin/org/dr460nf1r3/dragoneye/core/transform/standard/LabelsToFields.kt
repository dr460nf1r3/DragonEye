package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class LabelsToFields(
    val mode: Mode = Mode.COLUMNS,
    val keepLabels: List<String>? = null,
    /** The value of this label becomes the name of the value field. */
    val valueLabel: String? = null,
) {
    @Serializable
    internal enum class Mode {
        @SerialName("columns")
        COLUMNS,

        @SerialName("rows")
        ROWS,
    }
}

/**
 * Makes a column of each label, or a table with one row for each label.
 * Ported from packages/grafana-data/src/transformations/transformers/labelsToFields.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val LABELS_TO_FIELDS =
    stepWith<LabelsToFields> { frames, _ ->
        when (mode) {
            LabelsToFields.Mode.COLUMNS -> frames.map(::withLabelColumns)
            LabelsToFields.Mode.ROWS -> frames.flatMap { labelTables(it, frames) }
        }
    }

private fun LabelsToFields.withLabelColumns(frame: Frame): Frame {
    val kept = keepLabels.orEmpty().toSet()
    val values = LinkedHashMap<String, MutableSet<String>>()
    frame.fields.flatMap { it.labels.entries }.forEach { (name, value) ->
        if (name != valueLabel && (kept.isEmpty() || name in kept)) values.getOrPut(name, ::linkedSetOf) += value
    }
    checkSize(rows = frame.rows.toLong(), columns = frame.fields.size + values.values.sumOf { it.size })
    val added =
        values.flatMap { (name, texts) ->
            texts.map { text -> fieldNamed(name, Column.Texts(List(frame.rows) { text })) }
        }
    return frame.copy(fields = frame.fields.map { it.withoutLabels(valueLabel.takeIf(kept::permits)) } + added)
}

private fun Set<String>.permits(name: String?) = isEmpty() || name in this

// The names that the data source gives can have labels in them, which are columns now.
private fun Field.withoutLabels(valueLabel: String?): Field =
    if (labels.isEmpty()) {
        this
    } else {
        fieldNamed(labels[valueLabel] ?: name, column, options.copy(displayName = null))
    }

private fun LabelsToFields.labelTables(
    frame: Frame,
    frames: List<Frame>,
): List<Frame> =
    frame.fields.filter { it.labels.isNotEmpty() }.mapNotNull { field ->
        val names = keepLabels ?: field.labels.keys.toList()
        val fields =
            listOf(
                fieldNamed("label", Column.Texts(names)),
                fieldNamed("value", Column.Texts(names.map(field.labels::get))),
            )
        if (names.isEmpty()) null else frame.copy(name = sourceName(field, frame, frames), fields = fields)
    }
