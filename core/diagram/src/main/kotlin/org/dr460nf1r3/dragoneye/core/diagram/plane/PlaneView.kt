package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset

/** What a window shows of a plane: the point in its middle, and the pixels for one unit of the plane. */
@Immutable
internal data class PlaneView(
    val center: Offset,
    val scale: Float,
)
