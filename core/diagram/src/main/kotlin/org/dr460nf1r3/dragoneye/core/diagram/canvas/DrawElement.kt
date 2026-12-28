package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace

private const val BUTTON_CORNER = 0.3f
private const val LOCK_CORNER = 0.1f
private const val LOCK_BOW = 0.6f
private const val LOCK_LINE = 0.13f
private val LEAST_LINE = 1.dp
private val SELECTION = 2.dp

/** Draws in units of the plane. */
internal fun DrawScope.drawElement(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    val drawn = look.drawn
    if (drawn.fill != null) drawPath(look.outline, pen.colors.areaOf(drawn.fill))
    drawPicture(look)
    if (drawn.border != null) {
        val width =
            drawn.element.border.width
                .coerceAtLeast(LEAST_LINE.toPx() / place.view.scale)
        clipPath(look.outline) {
            drawPath(look.outline, pen.markOf(drawn.border), style = pen.strokes.withWidth(2 * width))
        }
    }
    if (drawn.hasImageGap) drawGap(look, place, pen)
    when (val figure = drawn.element.figure) {
        is CanvasFigure.Shape, is CanvasFigure.Metric -> writeLabel(look, place, pen)
        is CanvasFigure.Button -> drawButton(look, place, pen)
        is CanvasFigure.Server -> drawServer(drawn, figure.kind, pen)
        is CanvasFigure.Icon -> if (drawn.icon == null) drawFrame(look, place, pen) else drawSymbol(look, pen)
        is CanvasFigure.Other -> drawFrame(look, place, pen)
    }
}

private fun DrawScope.drawPicture(look: ElementLook) {
    val image = look.drawn.image ?: return
    val area = look.imageArea ?: return
    clipPath(look.outline) { with(image) { drawImage(look.fit, area) } }
}

/** Draws in pixels, so the frame has the same width with each zoom. */
internal fun DrawScope.drawSelection(
    rect: Rect,
    pen: PlanePen,
) {
    val space = SELECTION.toPx()
    val outer = rect.inflate(space)
    drawRoundRect(
        color = pen.colors.selection,
        topLeft = outer.topLeft,
        size = outer.size,
        cornerRadius = CornerRadius(2 * space),
        style = pen.strokes.withWidth(space),
    )
}

private fun DrawScope.writeLabel(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    if (look.drawn.element.figure.writing == null) return
    val color = look.drawn.color
    val wanted = if (color == null || color == MarkColor.Neutral) pen.colors.text else pen.markOf(color)
    writeText(look = look, place = place, pen = pen, wanted = wanted)
}

private fun DrawScope.writeText(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
    wanted: Color,
) {
    with(pen) {
        writeIn(
            text = look.text,
            box = look.box,
            below = look.above,
            place = place,
            color = colors.textOn(look.ground.colorIn(colors), wanted),
            area = look.ground.plateIn(colors),
        )
    }
}

// The lock says that the button does nothing.
private fun DrawScope.drawButton(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    val rect = look.drawn.rect
    val area = pen.colors.highlight
    val color = pen.colors.textOn(area, pen.colors.text)
    drawRoundRect(
        color = area,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rect.minDimension * BUTTON_CORNER),
    )
    with(pen) { writeIn(text = look.text, box = look.box, below = look.above, place = place, color = color) }
    drawLock(look.lock, color, style = pen.strokes.withWidth(look.lock.width * LOCK_LINE))
}

private fun DrawScope.drawLock(
    rect: Rect,
    color: Color,
    style: Stroke,
) {
    drawRoundRect(
        color = color,
        topLeft = rect.centerLeft,
        size = Size(width = rect.width, height = rect.height / 2),
        cornerRadius = CornerRadius(rect.width * LOCK_CORNER),
    )
    val bow = rect.width * LOCK_BOW
    val bowSize = Size(width = bow, height = rect.height - bow / 2)
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x = rect.center.x - bow / 2, y = rect.top + style.width / 2),
        size = bowSize,
        style = style,
    )
}

private fun DrawScope.drawSymbol(
    look: ElementLook,
    pen: PlanePen,
) {
    val icon = look.drawn.icon ?: return
    val wanted = look.drawn.color?.let(pen::markOf) ?: return
    val ground = look.ground.colorIn(pen.colors)
    val color = if (ground == pen.colors.surface) wanted else pen.colors.textOn(ground, wanted)
    with(icon) { drawIcon(look.drawn.rect, color) }
}

private fun DrawScope.drawGap(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    drawPath(look.outline, pen.colors.line, style = look.gap.withWidth(LEAST_LINE.toPx() / place.view.scale))
}

// An element that the app cannot draw is a frame with a text.
private fun DrawScope.drawFrame(
    look: ElementLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    drawGap(look, place, pen)
    writeText(look = look, place = place, pen = pen, wanted = pen.colors.text)
}
