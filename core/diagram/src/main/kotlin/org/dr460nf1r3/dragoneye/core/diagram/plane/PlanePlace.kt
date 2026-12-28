package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** Where the points of a plane are on the screen at one moment. The [density] is the pixels for one dp. */
@Immutable
internal data class PlanePlace(
    val view: PlaneView,
    val window: PlaneWindow,
    val density: Float,
) {
    val visible: Rect get() = window.visible(view)

    fun toScreen(point: Offset): Offset = window.toScreen(point, view)
}
