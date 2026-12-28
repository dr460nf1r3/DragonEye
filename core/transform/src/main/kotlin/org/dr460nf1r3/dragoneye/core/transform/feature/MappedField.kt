package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val DEFAULT_COLOR = "red"

/**
 * One field of the frame with the settings. The user chose its [handler], or its name says it.
 * Ported from public/app/features/transformers/fieldToConfigMapping/fieldToConfigMapping.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class MappedField private constructor(
    val field: Field,
    val name: String,
    private val mapping: FieldMapping?,
    val handler: OptionHandler?,
) {
    /** The user did not say anything about the field, and its name does not either. */
    val isFree: Boolean = mapping == null && handler == null

    val reducer: String get() = mapping?.reducerId ?: handler?.defaultReducer ?: "lastNotNull"

    val thresholdColor: String get() = mapping?.handlerArguments?.threshold?.color ?: DEFAULT_COLOR

    companion object {
        /** With [isNamedByDefault], a field that the user left without a meaning still has the one of its name. */
        fun allOf(
            frame: Frame,
            mappings: List<FieldMapping>,
            isNamedByDefault: Boolean = false,
        ): List<MappedField> =
            frame.fields.map { field ->
                val name = sourceName(field, frame, listOf(frame))
                val mapping = mappings.find { it.fieldName == name }
                val chosen = mapping?.handlerKey
                val isUnnamed = mapping != null && !(isNamedByDefault && chosen.isNullOrEmpty())
                val key = if (isUnnamed) chosen else name.lowercase()
                MappedField(field = field, name = name, mapping = mapping, handler = optionHandlerOf(key))
            }
    }
}

/** The options that the fields give together. The value of a field comes from [cellOf]. */
internal inline fun List<MappedField>.optionsFrom(cellOf: (MappedField) -> CellValue): FieldOptions =
    fold(OptionsDraft()) { draft, mapped ->
        val cell = cellOf(mapped)
        val handler = mapped.handler
        if (handler == null || cell == CellValue.Missing) draft else handler.write(draft, cell, mapped.thresholdColor)
    }.toOptions()
