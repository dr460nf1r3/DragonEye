package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/** The simple shapes of a drawing. A shape with a transparent colour is a mistake of the drawing, so it is here too. */
internal class DrawnShapes private constructor(
    private val canvas: Canvas,
) : Canvas by canvas {
    val lines = mutableListOf<Line>()
    val rects = mutableListOf<Rect>()
    val circles = mutableListOf<Circle>()
    val blocks = mutableListOf<Block>()

    // The glow of a gauge is drawn around the origin of a canvas that has moved.
    private val origins = ArrayDeque(listOf(Offset.Zero))

    override fun save() {
        origins.addLast(origins.last())
        canvas.save()
    }

    override fun restore() {
        origins.removeLast()
        canvas.restore()
    }

    override fun translate(
        dx: Float,
        dy: Float,
    ) {
        origins[origins.lastIndex] += Offset(x = dx, y = dy)
        canvas.translate(dx, dy)
    }

    override fun drawLine(
        p1: Offset,
        p2: Offset,
        paint: Paint,
    ) {
        lines += Line(start = p1, end = p2, color = paint.color)
    }

    override fun drawRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paint: Paint,
    ) {
        rects += Rect(left = left, top = top, right = right, bottom = bottom)
    }

    override fun drawRoundRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radiusX: Float,
        radiusY: Float,
        paint: Paint,
    ) {
        blocks +=
            Block(
                rect = Rect(left = left, top = top, right = right, bottom = bottom),
                color = paint.color,
                lineWidth = paint.strokeWidth.takeIf { paint.style == PaintingStyle.Stroke },
            )
    }

    override fun drawCircle(
        center: Offset,
        radius: Float,
        paint: Paint,
    ) {
        circles += Circle(center = center + origins.last(), radius = radius)
    }

    data class Line(
        val start: Offset,
        val end: Offset,
        val color: Color,
    )

    data class Circle(
        val center: Offset,
        val radius: Float,
    )

    /** The [lineWidth] is null for a block that is filled. */
    data class Block(
        val rect: Rect,
        val color: Color,
        val lineWidth: Float?,
    )

    companion object {
        fun drawn(
            size: Size,
            block: DrawScope.() -> Unit,
        ): DrawnShapes =
            DrawnShapes(Canvas(ImageBitmap(width = size.width.toInt(), height = size.height.toInt()))).also { shapes ->
                CanvasDrawScope().draw(
                    density = Density(1f),
                    layoutDirection = LayoutDirection.Ltr,
                    canvas = shapes,
                    size = size,
                    block = block,
                )
            }
    }
}
