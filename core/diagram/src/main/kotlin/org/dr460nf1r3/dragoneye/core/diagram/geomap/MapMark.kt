package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle

/** A symbol that keeps its size during a zoom, so its sizes are in dp. A color of null is transparent. */
@Immutable
internal data class MapMark(
    val at: Offset,
    val radius: Float,
    val color: MarkColor?,
    val look: Look = Look(),
    val rotation: Float = 0f,
    val text: String = "",
) {
    /** Equal for marks that look the same. */
    val sight: Int = listOf(radius, color, rotation, text).hashCode()

    /** What all marks of a layer have in common. The [side] is where the symbol is from its place, from -1 to 1. */
    @Immutable
    data class Look(
        val symbol: MapSymbol = MapSymbol.Disc,
        val opacity: Float = 1f,
        val side: Offset = Offset.Zero,
        val label: MapStyle.Label? = null,
    )
}
