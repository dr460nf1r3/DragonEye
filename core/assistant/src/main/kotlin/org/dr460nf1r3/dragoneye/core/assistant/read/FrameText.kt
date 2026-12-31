package org.dr460nf1r3.dragoneye.core.assistant.read

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.labelText
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.time.Instant
import java.time.ZoneId

/** Writes the result of a query or of a panel. The times are in the [zone]. */
internal class FrameText(
    private val moments: Moments,
    private val zone: ZoneId = moments.zone(),
) {
    /** The lines of a chart, or rows if the result has no time axis. */
    fun answer(
        data: PanelData,
        isTable: Boolean,
    ): ToolAnswer.Read {
        if (data.frames.isEmpty() && data.errors.isNotEmpty()) fail(data.errorText())
        val notes = listOf("The times are in the zone $zone.") + data.notes()
        val series = if (isTable) emptyList() else data.frames.flatMap { it.series() }
        return if (series.isEmpty()) {
            Listing<String>(ResultSize.Unit.ROWS) { it }.answer(data.frames.flatMap(::rows), notes)
        } else {
            Listing<SeriesLine>(ResultSize.Unit.SERIES, AssistantLimits.SERIES) { it.text(moments, zone) }
                .answer(series, notes)
        }
    }

    private fun PanelData.notes(): List<String> =
        listOfNotNull(
            errorText().takeIf { errors.isNotEmpty() },
            "The app does not have a transformation of this panel, so the values are as the queries gave them."
                .takeIf { unsupportedTransformations.isNotEmpty() },
        )

    private fun PanelData.errorText() = "A query failed: ${errors.values.joinToString { shortLine(it) }}"

    private fun rows(frame: Frame): List<String> =
        List(frame.fields.maxOfOrNull { it.column.size } ?: 0) { row ->
            frame.fields.joinToString(prefix = "- ") { field ->
                "${nameOf(field)}=${cell(field.column, row)}"
            }
        }

    // The frames of several series can have fields with the same name.
    private fun nameOf(field: Field): String {
        val labels = if (field.displayName == null && field.labels.isNotEmpty()) labelText(field.labels) else ""
        return shortLine(field.displayName ?: field.name) + labels
    }

    private fun cell(
        column: Column,
        row: Int,
    ): String =
        when (column) {
            is Column.Times -> column.epochMilliseconds[row]?.let { moments.text(Instant.ofEpochMilli(it), zone) }
            is Column.Numbers -> column.values[row]?.let(::numberText)
            is Column.Texts -> column.values[row]?.let(::shortLine)
            is Column.Booleans -> column.values[row]?.toString()
            is Column.Nested -> column.values[row]?.let { "(${it.size} nested tables)" }
        } ?: "-"
}
