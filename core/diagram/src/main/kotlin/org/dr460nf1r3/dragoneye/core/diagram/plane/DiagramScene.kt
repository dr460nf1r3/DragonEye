package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope

/** What one type of diagram has on the plane. The scene never changes, and new data gives a new one. */
@Stable
internal interface DiagramScene {
    /** The place of all elements, in units of the plane. */
    val bounds: Rect

    /** The limits of the zoom in dp for one unit. */
    val scales: PlaneScales

    /** The elements in the order in which they are drawn, so the last one is at the top. */
    val items: List<PlaneItem>

    /** The [items] by their ID, which is the same in new data. */
    val byId: Map<String, PlaneItem>

    /** The elements in the order in which a user reads them. */
    val listed: List<PlaneItem> get() = items

    /** Null shows all elements first. */
    val start: PlaneStart? get() = null

    /** Draws what is visible in the [place]. The [selected] element has a mark. */
    fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    )
}
