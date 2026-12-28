package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect

/** The part of a plane that is visible first. One unit is not more than [largest] dp there. */
@Immutable
internal data class PlaneStart(
    val space: Rect,
    val largest: Float = Float.POSITIVE_INFINITY,
)
