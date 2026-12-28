package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping

/**
 * The options of a field while the values of a row fill them.
 * The parts of a value mapping come from several fields.
 *
 * Ported from public/app/features/transformers/fieldToConfigMapping/fieldToConfigMapping.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal data class OptionsDraft(
    val options: FieldOptions = FieldOptions(),
    val mappedValues: List<CellValue>? = null,
    val colors: List<CellValue> = emptyList(),
    val texts: List<CellValue> = emptyList(),
)

internal fun OptionsDraft.toOptions(): FieldOptions =
    options.copy(
        mappings = mappedValues?.let(::mappingsOf),
        thresholds = options.thresholds?.run { copy(steps = steps.sortedBy { it.start }) },
    )

// The last row wins if a value is there two times.
private fun OptionsDraft.mappingsOf(values: List<CellValue>): List<ValueMapping> {
    val displays = LinkedHashMap<String, ValueMapping.Display>()
    values.forEachIndexed { index, value ->
        if (value != CellValue.Missing) {
            displays[value.plainText().orEmpty()] =
                ValueMapping.Display(
                    text = texts.getOrNull(index)?.plainText(),
                    color = colors.getOrNull(index)?.plainText(),
                )
        }
    }
    return displays.map { (value, display) -> ValueMapping.Exact(value = value, display = display) }
}

/** The options of the [draft] win. It only has options that a field of a frame can give. */
internal fun FieldOptions.changedBy(draft: FieldOptions): FieldOptions =
    copy(
        unit = draft.unit ?: unit,
        decimals = draft.decimals ?: decimals,
        min = draft.min ?: min,
        max = draft.max ?: max,
        thresholds = draft.thresholds ?: thresholds,
        mappings = draft.mappings ?: mappings,
        displayName = draft.displayName ?: displayName,
        color = draft.color ?: color,
    )
