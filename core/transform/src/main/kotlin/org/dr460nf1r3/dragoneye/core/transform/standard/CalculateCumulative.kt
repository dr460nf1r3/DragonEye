package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem

/**
 * Adds each value to the ones before it. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.Cumulative.values(frames: List<Frame>): ValueSource {
    if (reducer != CalculateOptions.SUM && reducer != CalculateOptions.MEAN) throw unsupportedReducer(reducer)
    return { frame ->
        selectedField(field, frame, frames)?.let { selected ->
            var total = 0.0
            Column.Numbers(
                selected.column.numericCells().mapIndexed { row, value ->
                    total += value ?: 0.0
                    if (reducer == CalculateOptions.SUM) total else total / (row + 1)
                },
            )
        }
    }
}

/** The field with this [name], or the first number if the user chooses none. */
internal fun selectedField(
    name: String,
    frame: Frame,
    frames: List<Frame>,
): Field? {
    val matcher = if (name.isEmpty()) Matcher.ByType(ColumnType.NUMBER) else Matcher.ByNames(setOf(name))
    return frame.fields.find { matcher.matches(it, frame, frames) }
}

internal fun unsupportedReducer(reducer: String): TransformationProblem =
    calculationProblem("Unsupported reducer: $reducer")

internal fun calculationProblem(reason: String): TransformationProblem =
    TransformationProblem("Add field from calculation transformation - $reason")
