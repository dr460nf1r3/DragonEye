package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen

private const val MOST = 200
private const val PLATE = 0.85f
private val PADDING = 2.dp

internal val Align.share: Float
    get() =
        when (this) {
            Align.START -> 0f
            Align.CENTER -> 0.5f
            Align.END -> 1f
        }

internal val MapStyle.Label.isCentered: Boolean
    get() = horizontal == Align.CENTER && vertical == Align.CENTER && right == 0f && down == 0f

/** The texts of a map. A text that would cover another one is not drawn, as in Grafana. */
internal class MapLabels(
    private val pen: PlanePen,
) {
    private val taken = mutableListOf<Rect>()

    /** A text in the middle of a symbol would not be readable, so it is below the [space] of the symbol. */
    fun DrawScope.write(
        text: String,
        label: MapStyle.Label?,
        at: Offset,
        space: Float = 0f,
    ) {
        if (label == null || text.isBlank() || taken.size >= MOST) return
        val isBelow = space > 0 && label.isCentered
        val anchor =
            if (isBelow) {
                at + Offset(x = 0f, y = space + PADDING.toPx())
            } else {
                at + Offset(x = label.right.dp.toPx(), y = label.down.dp.toPx())
            }
        if (!isHidden(anchor)) draw(text = text, label = label, anchor = anchor, isBelow = isBelow)
    }

    // The anchor always is in the area of the text, so most of the hidden texts need no measurement.
    private fun isHidden(anchor: Offset) = taken.any { it.contains(anchor) }

    private fun DrawScope.draw(
        text: String,
        label: MapStyle.Label,
        anchor: Offset,
        isBelow: Boolean,
    ) {
        val layout = pen.steady(text, label.size)
        val size = layout.size.toSize()
        val left = anchor.x - size.width * label.horizontal.share
        val top = if (isBelow) anchor.y else anchor.y - size.height * label.vertical.share
        val area = Rect(Offset(x = left, y = top), size).inflate(PADDING.toPx())
        if (taken.any(area::overlaps)) return
        taken += area
        drawRoundRect(
            color = pen.colors.surface,
            topLeft = area.topLeft,
            size = area.size,
            cornerRadius = CornerRadius(PADDING.toPx() * 2),
            alpha = PLATE,
        )
        drawText(layout, pen.colors.text, topLeft = Offset(x = left, y = top))
    }
}
