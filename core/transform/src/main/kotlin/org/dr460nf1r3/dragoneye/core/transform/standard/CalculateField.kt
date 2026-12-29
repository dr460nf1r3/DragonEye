package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val INDEX_NAME = "Row"
private const val SHARE_UNIT = "percentunit"

/** The new values of a frame, or null if the calculation does not fit the frame. */
internal typealias ValueSource = (Frame) -> Column?

/**
 * Adds a field that is calculated from the others. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val CALCULATE_FIELD: StepReader =
    stepWith<CalculateOptions> { frames, zones ->
        val isJoined = isTimeSeries && !(mode == CalculateOptions.BINARY && binary.hasNumber())
        calculated(if (isJoined) frames.withColumns() else frames, zones)
    }

private fun CalculateOptions.calculated(
    frames: List<Frame>,
    zones: Zones,
): List<Frame> {
    val sides = binary.sidesIn(frames)
    val values = if (mode == CalculateOptions.BINARY) sides.values(frames) else valuesOf(frames, zones)
    return when {
        mode == CalculateOptions.INDEX -> {
            frames.map(::withIndex)
        }

        mode == CalculateOptions.BINARY && sides.type != null -> {
            frames.mapNotNull { withEachOfType(it, frames, sides) }
        }

        values == null -> {
            frames
        }

        else -> {
            val name = nameOf(sides)
            frames.mapNotNull { withValues(it, values(it), name) }
        }
    }
}

private fun CalculateOptions.valuesOf(
    frames: List<Frame>,
    zones: Zones,
): ValueSource? =
    when (mode) {
        CalculateOptions.REDUCE_ROW -> (reduce ?: CalculateOptions.Row()).values(frames)
        CalculateOptions.CUMULATIVE -> (cumulative ?: CalculateOptions.Cumulative()).values(frames)
        CalculateOptions.WINDOW -> (window ?: CalculateOptions.Window()).values(frames)
        CalculateOptions.UNARY -> (unary ?: CalculateOptions.Unary()).values(frames)
        CalculateOptions.TEMPLATE -> template?.takeIf { it.template.isNotEmpty() }?.values(frames, zones.panel)
        else -> null
    }

private fun CalculateOptions.withValues(
    frame: Frame,
    values: Column?,
    name: String,
): Frame? {
    val shown = alias?.ifEmpty { null }
    val time = frame.fields.find { it.column is Column.Times }.takeIf { isTimeSeries }
    val kept = if (isReplacing) listOfNotNull(time) else frame.fields
    return if (values == null) {
        frame.takeUnless { isReplacing }
    } else {
        frame.copy(fields = kept + calculatedField(shown ?: name, values, FieldOptions(displayName = shown)))
    }
}

private fun CalculateOptions.withIndex(frame: Frame): Frame {
    val isShare = index?.isShare == true
    val divisor = if (isShare) frame.rows else 1
    val rows = Column.Numbers(List(frame.rows) { it.toDouble() / divisor })
    val field = calculatedField(alias ?: INDEX_NAME, rows, FieldOptions(unit = SHARE_UNIT.takeIf { isShare }))
    return frame.copy(fields = if (isReplacing) listOf(field) else frame.fields + field)
}

private fun calculatedField(
    name: String,
    values: Column,
    options: FieldOptions,
) = Field(name = name, labels = emptyMap(), displayName = null, column = values, options = options)
