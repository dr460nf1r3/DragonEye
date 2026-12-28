package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.transform.standard.scriptNumber

private const val MAX_DECIMALS = 15.0
private const val FIXED = "fixed"
private const val ALL_VALUES = "allValues"

internal const val NAME_KEY: String = "field.name"
internal const val VALUE_KEY: String = "field.value"
internal const val LABEL_KEY: String = "field.label"

private val HANDLERS =
    listOf(
        OptionHandler(NAME_KEY),
        OptionHandler(VALUE_KEY),
        OptionHandler(LABEL_KEY),
        OptionHandler("__ignore"),
        OptionHandler("max") { value, _ -> change { copy(max = value.number() ?: max) } },
        OptionHandler("min") { value, _ -> change { copy(min = value.number() ?: min) } },
        OptionHandler("unit") { value, _ -> change { copy(unit = value.plainText()) } },
        OptionHandler("decimals") { value, _ -> change { copy(decimals = value.decimals() ?: decimals) } },
        OptionHandler("displayName") { value, _ -> change { copy(displayName = value.plainText()) } },
        OptionHandler("color") { value, _ -> change { copy(color = value.color() ?: color) } },
        OptionHandler("threshold1") { value, color -> change { copy(thresholds = thresholds.with(value, color)) } },
        OptionHandler("mappings.value", defaultReducer = ALL_VALUES) { value, _ ->
            copy(mappedValues = value.several() ?: mappedValues)
        },
        OptionHandler("mappings.color", defaultReducer = ALL_VALUES) { value, _ ->
            copy(colors = value.several() ?: colors)
        },
        OptionHandler("mappings.text", defaultReducer = ALL_VALUES) { value, _ ->
            copy(texts = value.several() ?: texts)
        },
    ).associateBy(OptionHandler::key)

/**
 * What a field can mean for the options of another one. Null for
 * a key that Grafana does not have.
 *
 * Ported from public/app/features/transformers/fieldToConfigMapping/fieldToConfigMapping.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun optionHandlerOf(key: String?): OptionHandler? = HANDLERS[key]

private fun OptionsDraft.change(change: FieldOptions.() -> FieldOptions) = copy(options = options.change())

private fun CellValue.several() = (this as? CellValue.Several)?.values

private fun CellValue.number(): Double? =
    when (this) {
        is CellValue.Text -> if (value.isEmpty()) null else scriptNumber(value)
        is CellValue.Number -> value
        is CellValue.Flag -> if (isTrue) 1.0 else 0.0
        is CellValue.Time -> epochMilliseconds.toDouble()
        is CellValue.Several, is CellValue.Nested, CellValue.Missing -> null
    }?.takeUnless(Double::isNaN)

private fun CellValue.decimals(): Int? =
    number()?.takeIf { it in 0.0..MAX_DECIMALS && it == it.toInt().toDouble() }?.toInt()

private fun CellValue.color(): FieldColor? =
    (this as? CellValue.Text)?.value?.takeIf(::isColor)?.let { FieldColor(mode = FIXED, fixed = it) }

private fun Thresholds?.with(
    value: CellValue,
    color: String,
): Thresholds? =
    value.number()?.let { start ->
        val steps = this?.steps.orEmpty() + Thresholds.Step(start = start, color = color)
        Thresholds(mode = Thresholds.Mode.ABSOLUTE, steps = steps)
    } ?: this
