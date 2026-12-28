package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen

private const val MOST = 200
private const val PLATE = 0.85f
private val PADDING = 2.dp
private val NO_TEXT = Dimension.Text("")

internal val Align.share: Float
    get() =
        when (this) {
            Align.START -> 0f
            Align.CENTER -> 0.5f
            Align.END -> 1f
        }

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
        val layout = with(pen) { steady(text, label.size) }
        val size = layout.size.toSize()
        val isCentered = label.copy(text = NO_TEXT, size = 0f) == MapStyle.Label(NO_TEXT, size = 0f)
        val left = at.x + label.right.dp.toPx() - size.width * label.horizontal.share
        val below = if (isCentered && space > 0) size.height / 2 + space + PADDING.toPx() else label.down.dp.toPx()
        val top = at.y + below - size.height * label.vertical.share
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
