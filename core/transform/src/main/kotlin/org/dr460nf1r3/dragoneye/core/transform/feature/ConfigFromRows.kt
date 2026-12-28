package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem

/**
 * Each row of the [config] has the name of a field and its options.
 * Ported from public/app/features/transformers/configFromQuery/configFromQueryDynamic.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun ConfigFromDataOptions.configuredByRows(
    frames: List<Frame>,
    config: Frame,
): List<Frame> {
    val nameField = applyTo.text("options")
    if (nameField.isNullOrEmpty() || frames.size == 1) return frames
    val options = optionsByName(config, nameField, mappings)
    return frames.filter { it !== config }.map { frame ->
        val fields =
            frame.fields.map { field ->
                val changes = options[sourceName(field, frame, listOf(frame))]
                if (changes == null) field else field.copy(options = field.options.changedBy(changes))
            }
        frame.copy(fields = fields)
    }
}

private fun optionsByName(
    config: Frame,
    nameField: String,
    mappings: List<FieldMapping>,
): Map<String, FieldOptions> {
    val fields = MappedField.allOf(config, mappings, isNamedByDefault = true)
    val names =
        fields.find { it.name == nameField }?.run { field.column as? Column.Texts }
            ?: throw TransformationProblem("Invalid Source Field")
    val others = fields.filter { it.name != nameField }
    val options = LinkedHashMap<String, FieldOptions>()
    names.values.forEachIndexed { row, value ->
        val name = value ?: "null"
        if (name in options) throw TransformationProblem("Config query returned duplicate rows for field '$name'")
        options[name] = others.optionsFrom { it.field.column.cellAt(row) }
    }
    return options
}
