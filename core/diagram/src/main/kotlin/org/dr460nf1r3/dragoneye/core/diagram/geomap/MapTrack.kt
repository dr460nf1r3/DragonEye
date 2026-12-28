package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf

/** A line through at least one of its [stops]. It has the color and the width of the nearest one. */
@Immutable
internal data class MapTrack(
    val stops: List<Stop>,
    val arrow: Arrow = Arrow.NONE,
    /** The length of an arrow for a line that is 1 dp wide. */
    val arrowLength: Float = 0f,
    val text: String = "",
    val label: MapStyle.Label? = null,
) {
    val bounds: Rect = boundsOf(stops.map { it.at })

    /** The [width] is in dp, and so is the [gap] between the place and the line. */
    data class Stop(
        val at: Offset,
        val color: MarkColor?,
        val width: Float,
        val gap: Float = 0f,
    )
}
