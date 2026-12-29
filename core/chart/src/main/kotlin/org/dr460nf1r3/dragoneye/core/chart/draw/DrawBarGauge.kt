package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val UNLIT_ALPHA = 0.25f

internal fun DrawScope.drawBarGauge(
    scene: BarScene,
    share: Float,
    colors: ChartColors,
) {
    val end = share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    if (scene.cells.isEmpty()) {
        if (scene.bar.hasTrack) drawRoundRect(colors.track, cornerRadius = scene.corner)
        val filled = scene.partOf(start = 0f, end = end)
        drawRoundRect(
            brush = scene.brushAt(end),
            topLeft = filled.topLeft,
            size = filled.size,
            cornerRadius = scene.corner,
        )
    }
    scene.cells.forEach { cell ->
        drawRoundRect(
            color = cell.color,
            topLeft = cell.area.topLeft,
            size = cell.area.size,
            cornerRadius = scene.cellCorner,
            alpha = if (cell.start < end) 1f else UNLIT_ALPHA,
        )
    }
}
