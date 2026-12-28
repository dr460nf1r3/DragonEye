package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matcherOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * The values of one frame are the options of the fields of the others.
 * Ported from public/app/features/transformers/configFromQuery/configFromQuery.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val CONFIG_FROM_DATA: StepReader =
    stepWith<ConfigFromDataOptions> { frames, _ ->
        val config = frames.find { it.refId == configRefId }
        when {
            config == null -> frames
            applyTo.text("id") == "dynamic_field_name" -> configuredByRows(frames, config)
            else -> configured(frames, config)
        }
    }

internal fun JsonObject?.text(name: String): String? = (this?.get(name) as? JsonPrimitive)?.contentOrNull

private fun ConfigFromDataOptions.configured(
    frames: List<Frame>,
    config: Frame,
): List<Frame> {
    val matcher = matcher()
    val options = optionsOf(MappedField.allOf(config, mappings))
    return frames.filter { it !== config || frames.size == 1 }.map { frame ->
        val fields =
            frame.fields.map { field ->
                if (matcher.matches(field, frame, frames)) {
                    field.copy(options = field.options.changedBy(options))
                } else {
                    field
                }
            }
        frame.copy(fields = fields)
    }
}

private fun ConfigFromDataOptions.matcher(): Matcher =
    if (applyTo == null) {
        Matcher.ByType(ColumnType.NUMBER)
    } else {
        matcherOf(applyTo) ?: throw TransformationProblem("Unknown field matcher: ${applyTo.text("id").orEmpty()}")
    }

private fun optionsOf(fields: List<MappedField>): FieldOptions =
    fields.optionsFrom { mapped ->
        calculationOf(mapped.reducer)?.let(mapped.field.column::reduced) ?: CellValue.Missing
    }
