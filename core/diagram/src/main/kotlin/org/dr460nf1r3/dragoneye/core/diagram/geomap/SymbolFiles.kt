package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.diagram.canvas.foreignHostOf
import org.dr460nf1r3.dragoneye.core.diagram.icon.icons

private val Align.side: Float
    get() =
        when (this) {
            Align.START -> -1f
            Align.CENTER -> 0f
            Align.END -> 1f
        }

/** A symbol that the app cannot load or draw is a disc. */
internal suspend fun PanelFiles.lookOf(
    style: MapStyle,
    opacity: Float,
): MapMark.Look {
    val path = style.symbol.fixed
    val symbol =
        when {
            path.endsWith("/circle.svg") || foreignHostOf(path) != null -> MapSymbol.Disc
            path.endsWith("/square.svg") -> MapSymbol.Square
            else -> icons(setOf(path))[path]?.let(MapSymbol::Icon) ?: MapSymbol.Disc
        }
    return MapMark.Look(
        symbol = symbol,
        opacity = (style.opacity * opacity).coerceIn(minimumValue = 0f, maximumValue = 1f),
        side = Offset(x = style.horizontal.side, y = style.vertical.side),
        label = style.label,
    )
}
