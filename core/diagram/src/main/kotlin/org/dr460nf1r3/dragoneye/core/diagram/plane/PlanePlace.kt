package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

private const val SMALLEST_TEXT = 8f

/** Where the points of a plane are on the screen at one moment. The [density] is the pixels for one dp. */
@Immutable
internal data class PlanePlace(
    val view: PlaneView,
    val window: PlaneWindow,
    val density: Float,
) {
    val visible: Rect get() = window.visible(view)

    fun toPlane(point: Offset): Offset = window.toPlane(point, view)

    fun toScreen(point: Offset): Offset = window.toScreen(point, view)
}

/** Whether a text of this [size] is large enough to read. The user chose the [fontScale] in Android. */
internal fun PlanePlace.isLegible(
    size: Float,
    fontScale: Float,
): Boolean = size * view.scale >= SMALLEST_TEXT * fontScale * density
