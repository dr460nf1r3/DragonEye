package org.dr460nf1r3.dragoneye.core.diagram.canvas

import android.content.res.Resources
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.uniqueIds
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FieldValues
import org.dr460nf1r3.dragoneye.core.diagram.dimension.lastRow
import org.dr460nf1r3.dragoneye.core.diagram.dimension.numberAt
import org.dr460nf1r3.dragoneye.core.diagram.icon.icons
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

private const val DEFAULT_LINE = 2f
private const val MOST_TEXTS = 12

/**
 * The direction of a line is ported from public/app/features/dimensions/direction.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal suspend fun canvasDiagram(
    request: DiagramRequest,
    content: CanvasContent,
): Diagram {
    if (content.elements.isEmpty()) return Diagram.Message(request.words.getString(R.string.diagram_no_data))
    val panel = request.input.panel
    val size = panelSize(panel.grid, hasTitle = panel.title.isNotBlank())
    val values = FieldValues(request.frames)
    val paths =
        content.elements
            .mapNotNull { element -> (element.figure as? CanvasFigure.Icon)?.run { values.textOf(path) } }
            .filter { foreignHostOf(it) == null }
            .toSet()
    val pictured = listOfNotNull(content.frame) + content.elements
    val sources =
        pictured
            .mapNotNull { element -> element.image?.run { values.textOf(source) to element.place.within(size).size } }
            .groupingBy { it.first }
            .fold(Size.Zero) { largest, (_, space) -> largest.around(space) }
    val files = request.input.files
    val elements =
        ElementValues(
            values = values,
            words = request.words,
            icons = files.icons(paths),
            images = files.images(sources),
        )
    val ids = uniqueIds(content.elements.map { it.name })
    val drawn =
        content.elements.mapIndexed { index, element -> elements.drawn(ids[index], element, size) }
    val lines =
        content.elements.flatMapIndexed { index, element ->
            element.connections.mapNotNull {
                lineOf(connection = it, source = drawn[index].space, elements = drawn, panel = size, values = values)
            }
        }
    val frame = content.frame?.run { elements.drawn(id = "", element = this, panel = size) }
    val scene = CanvasScene(elements = drawn, lines = lines, frame = frame?.takeIf { it.isVisible })
    return Diagram.Drawing(scene, descriptionOf(drawn.filter { it.isTold }.map { it.item }, request.words))
}

private fun Size.around(other: Size) =
    Size(width = maxOf(a = width, b = other.width), height = maxOf(a = height, b = other.height))

private fun descriptionOf(
    told: List<PlaneItem>,
    words: Resources,
): String {
    val texts =
        told.take(MOST_TEXTS).joinToString { item ->
            (listOf(item.title) + item.facts.map { it.value }).joinToString(" ")
        }
    return if (texts.isEmpty()) {
        words.getString(R.string.diagram_canvas)
    } else {
        words
            .getString(R.string.diagram_canvas_texts, texts)
    }
}

private fun lineOf(
    connection: CanvasConnection,
    source: Rect,
    elements: List<DrawnElement>,
    panel: Size,
    values: FieldValues,
): DrawnLine? {
    val target =
        if (connection.target == null) {
            Rect(Offset.Zero, panel)
        } else {
            elements.lastOrNull { it.element.name == connection.target }?.space ?: return null
        }
    val start = source.pointAt(x = connection.from.x, y = connection.from.y)
    val end = target.pointAt(x = connection.to.x, y = connection.to.y)
    val first = connection.firstFrom?.run { Offset(x, y) } to connection.firstTo?.run { Offset(x, y) }
    val radius = connection.radius?.let { values.scaleOf(it).last.coerceAtLeast(0f) } ?: 0f
    val corners = connection.corners.map { Offset(x = it.x, y = it.y) }
    val line =
        bentLine(start = start, end = end, corners = corners, first = (first.first ?: start) to (first.second ?: end))
    return DrawnLine(
        points = roundedLine(line, radius),
        width = connection.width?.let { values.scaleOf(it).last.coerceAtLeast(0f) } ?: DEFAULT_LINE,
        color = connection.color?.let(values::colorOf),
        arrow = connection.direction.within(values),
        style = connection.style,
    )
}

private fun CanvasConnection.Direction.within(values: FieldValues): Arrow {
    val field = values.find(field) ?: return fixed
    val number = field.lastRow?.let(field::numberAt)
    return when {
        number == null || number > 0 -> Arrow.FORWARD
        number < 0 -> Arrow.REVERSE
        else -> Arrow.NONE
    }
}
