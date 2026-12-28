package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasElement
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

/** An element with the newest values of the data. A color is null if the element is transparent there. */
internal data class DrawnElement(
    val element: CanvasElement,
    val item: PlaneItem,
    val rect: Rect,
    val fill: MarkColor?,
    val border: MarkColor?,
    val text: String,
    /** The one of the text or of the icon. */
    val color: MarkColor?,
    val image: CanvasImage? = null,
    val icon: SvgIcon? = null,
    /** The colours of a server. */
    val lamps: Lamps = Lamps(),
) {
    val hasImageGap: Boolean = image == null && element.image != null

    /** The element after its rotation. */
    val space: Rect = rect.turned(element.place.rotation)

    /** Whether the element says more than the name that Grafana gave it. */
    val isTold: Boolean = item.run { facts.isNotEmpty() || note.isNotEmpty() || title != element.name }

    val isOpaque: Boolean = image != null || fill != null
    val isVisible: Boolean = isOpaque || border != null || element.image != null

    data class Lamps(
        val status: MarkColor? = null,
        val bulb: MarkColor? = null,
    )
}
