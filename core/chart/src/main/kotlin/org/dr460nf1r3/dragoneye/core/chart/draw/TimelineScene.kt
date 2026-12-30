package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineStyle
import org.dr460nf1r3.dragoneye.core.chart.data.blockWindow
import org.dr460nf1r3.dragoneye.core.chart.data.margin
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement

private const val MAX_NAME_SHARE = 0.35f
private val NAME_GAP = 8.dp

/** The rows of a [model] below each other. The [size] is the one of all rows, and the [labels] are below them. */
internal class TimelineScene(
    model: TimelineModel,
    style: TimelineStyle,
    labels: PlaceLabels,
    val size: Size,
    text: PlotText,
    colors: ChartColors,
) {
    // The dashboard can hide the axis with the names. They stay below the chart in full screen.
    private val TimelineRow.name: String
        get() =
            if (field.options.graph
                    ?.axis
                    ?.placement == Placement.HIDDEN
            ) {
                ""
            } else {
                field.name
            }

    private val height = size.height / model.rows.size
    private val names = model.rows.map { text.measure(it.name, size.width * MAX_NAME_SHARE) }
    private val nameWidth = names.maxOfOrNull { it.size.width } ?: 0
    private val left = if (nameWidth == 0) 0f else nameWidth + text.pixels(NAME_GAP)

    /** The place of a point in time in each of the rows. */
    val frame =
        PlotFrame(
            Rect(left = left, top = 0f, right = maxOf(a = size.width, b = left + 1), bottom = size.height),
            model.window,
            model.margin,
        )
    val rows: List<Row> =
        model.rows.mapIndexed { index, row ->
            val area = frame.area.copy(top = index * height, bottom = (index + 1) * height)
            val blocks =
                blocksOf(
                    row = row,
                    frame = PlotFrame(area, model.blockWindow),
                    style = style,
                    text = text,
                    colors = colors,
                )
            Row(
                name = names[index],
                place = Offset(x = 0f, y = area.center.y - names[index].size.height / 2),
                blocks = blocks,
                marks = runMarksOf(blocks, area, text),
            )
        }
    val timeLabels: List<Pair<Float, TextLayoutResult>> =
        labels.labelsOf(frame = frame, text = text, width = size.width)

    data class Row(
        val name: TextLayoutResult,
        val place: Offset,
        val blocks: List<TimelineBlock>,
        val marks: List<RunMark>,
    )
}

internal fun DrawScope.drawNames(
    scene: TimelineScene,
    color: Color,
) {
    scene.rows.forEach { row -> drawText(row.name, color, row.place) }
}

internal fun DrawScope.drawTimeline(
    scene: TimelineScene,
    events: EventScene,
    cursor: Long?,
    colors: ChartColors,
) {
    scene.rows.forEach { row ->
        row.blocks.forEach { drawTimelineBlock(it) }
        row.marks.forEach { drawRunMark(it) }
    }
    drawEvents(events, scene.frame.area, edge = colors.surface)
    if (cursor != null) {
        val area = scene.frame.area.copy(right = size.width)
        drawCursorOnBlocks(x = PlotFrame(area, scene.frame.window).xOf(cursor), area = area, colors = colors)
    }
}

internal fun DrawScope.drawTimeAxis(
    scene: TimelineScene,
    top: Float,
    color: Color,
) {
    for ((middle, label) in scene.timeLabels) {
        drawText(label, color, Offset(x = middle - label.size.width / 2, y = top))
    }
}
