package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Label
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneText

// The size of the texts of a page of Grafana.
private const val PAGE_TEXT = 14f
private const val INSET = 0.1f
private const val LOCK_SPACE = 24f
private const val LOCK_SIZE = 14f
private const val BUTTON_CORNER = 0.3f
private const val LOCK_BOW = 0.6f
private const val LOCK_LINE = 0.13f
private const val DASH = 4f
private val LEAST_LINE = 1.dp
private val SELECTION = 2.dp

/** The [ground] is what the text of the element is on. */
internal fun DrawScope.drawElement(
    drawn: DrawnElement,
    ground: Ground,
    place: PlanePlace,
    pen: PlanePen,
) {
    val figure = drawn.element.figure
    val outline = drawn.outlineOn(place)
    val fill = drawn.fill?.let(pen.colors::areaOf)
    if (fill != null) drawPath(outline, fill)
    val image = drawn.element.image
    if (image != null && drawn.image != null) {
        val space = placeOf(image.fit, drawn.image.size, drawn.rect).shownOn(place)
        clipPath(outline) { with(drawn.image) { drawImage(image.fit, space) } }
    }
    if (drawn.border != null) {
        val width = (drawn.element.border.width * place.view.scale).coerceAtLeast(LEAST_LINE.toPx())
        clipPath(outline) { drawPath(outline, pen.colors.markOf(drawn.border), style = Stroke(2 * width)) }
    }
    if (drawn.hasImageGap) drawGap(outline, place, pen)
    when (figure) {
        is CanvasFigure.Shape, is CanvasFigure.Metric -> {
            writeLabel(
                drawn = drawn,
                ground = ground,
                place = place,
                pen = pen,
            )
        }

        is CanvasFigure.Button -> {
            drawButton(drawn = drawn, label = figure.label, place = place, pen = pen)
        }

        is CanvasFigure.Server -> {
            drawServer(drawn = drawn, kind = figure.kind, place = place, pen = pen)
        }

        is CanvasFigure.Icon -> {
            drawSymbol(drawn = drawn, ground = ground, place = place, pen = pen)
        }

        is CanvasFigure.Other -> {
            drawFrame(drawn = drawn, ground = ground, place = place, pen = pen)
        }
    }
}

internal fun DrawScope.drawSelection(
    rect: Rect,
    color: Color,
) {
    val space = SELECTION.toPx()
    val outer = rect.inflate(space)
    drawRoundRect(
        color = color,
        topLeft = outer.topLeft,
        size = outer.size,
        cornerRadius = CornerRadius(2 * space),
        style = Stroke(space),
    )
}

private fun DrawnElement.outlineOn(place: PlanePlace): Path {
    val figure = element.figure
    val form = if (figure is CanvasFigure.Shape) figure.form else Form.RECTANGLE
    return outlineOf(form, rect.shownOn(place), radius = element.border.radius * place.view.scale)
}

private fun DrawScope.writeLabel(
    drawn: DrawnElement,
    ground: Ground,
    place: PlanePlace,
    pen: PlanePen,
) {
    val label = drawn.element.figure.writing ?: return
    val hasInset = (drawn.element.figure as? CanvasFigure.Shape)?.run { form != Form.RECTANGLE } == true
    val box = if (hasInset) drawn.rect.shrunk(INSET) else drawn.rect
    val color = drawn.color?.takeIf { it != MarkColor.Neutral }
    val wanted = if (color == null) pen.colors.text else pen.colors.markOf(color)
    with(pen) {
        writeIn(
            text = drawn.text.toPlane(label, box.width),
            box = box,
            below = label.vertical.share,
            place = place,
            color = colors.textOn(ground.color, wanted),
            area = ground.plate,
        )
    }
}

private fun String.toPlane(
    label: Label,
    width: Float,
) = PlaneText(
    text = this,
    size = label.size ?: PAGE_TEXT,
    width = width,
    lines = PlaneText.ALL_LINES,
    align =
        when (label.horizontal) {
            Align.START -> TextAlign.Left
            Align.CENTER -> TextAlign.Center
            Align.END -> TextAlign.Right
        },
)

private val Align.share: Float
    get() =
        when (this) {
            Align.START -> 0f
            Align.CENTER -> 0.5f
            Align.END -> 1f
        }

private fun Rect.shrunk(share: Float) =
    Rect(
        left = left + width * share,
        top = top + height * share,
        right = right - width * share,
        bottom = bottom - height * share,
    )

// The lock says that the button does nothing.
private fun DrawScope.drawButton(
    drawn: DrawnElement,
    label: Label,
    place: PlanePlace,
    pen: PlanePen,
) {
    val rect = drawn.rect.shownOn(place = place)
    val area = pen.colors.highlight
    val color = pen.colors.textOn(area, pen.colors.text)
    drawRoundRect(
        color = area,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rect.minDimension * BUTTON_CORNER),
    )
    val space = LOCK_SPACE.coerceAtMost(drawn.rect.width / 2)
    val box = drawn.rect.copy(left = drawn.rect.left + space)
    with(pen) {
        writeIn(
            text = drawn.text.toPlane(label, box.width),
            box = box,
            below = Align.CENTER.share,
            place = place,
            color = color,
        )
    }
    val size = LOCK_SIZE.coerceAtMost(drawn.rect.height / 2)
    val lock = Rect(Offset(x = drawn.rect.left + space - size / 2, y = drawn.rect.center.y), size / 2)
    drawLock(lock.shownOn(place), color)
}

private fun DrawScope.drawLock(
    rect: Rect,
    color: Color,
) {
    val body = rect.copy(top = rect.center.y)
    drawRoundRect(
        color = color,
        topLeft = body.topLeft,
        size = body.size,
        cornerRadius = CornerRadius(rect.width * INSET),
    )
    val bow = rect.width * LOCK_BOW
    val bowSize = Size(width = bow, height = rect.height - bow / 2)
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x = rect.center.x - bow / 2, y = rect.top + rect.width * LOCK_LINE / 2),
        size = bowSize,
        style = Stroke(rect.width * LOCK_LINE),
    )
}

private fun DrawScope.drawSymbol(
    drawn: DrawnElement,
    ground: Ground,
    place: PlanePlace,
    pen: PlanePen,
) {
    if (drawn.icon == null) {
        drawFrame(drawn = drawn, ground = ground, place = place, pen = pen)
    } else {
        val wanted = drawn.color?.let(pen.colors::markOf) ?: return
        val color = if (ground.color == pen.colors.surface) wanted else pen.colors.textOn(ground.color, wanted)
        with(drawn.icon) { drawIcon(drawn.rect.shownOn(place), color) }
    }
}

private fun DrawScope.drawGap(
    outline: Path,
    place: PlanePlace,
    pen: PlanePen,
) {
    val dash = DASH * place.view.scale
    drawPath(
        path = outline,
        color = pen.colors.line,
        style =
            Stroke(width = LEAST_LINE.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

// An element that the app cannot draw is a frame with a text.
private fun DrawScope.drawFrame(
    drawn: DrawnElement,
    ground: Ground,
    place: PlanePlace,
    pen: PlanePen,
) {
    drawGap(drawn.outlineOn(place), place, pen)
    with(pen) {
        writeIn(
            text = drawn.text.toPlane(Label(), drawn.rect.width),
            box = drawn.rect,
            below = Align.CENTER.share,
            place = place,
            color = colors.textOn(area = ground.color, wanted = colors.text),
            area = ground.plate,
        )
    }
}
