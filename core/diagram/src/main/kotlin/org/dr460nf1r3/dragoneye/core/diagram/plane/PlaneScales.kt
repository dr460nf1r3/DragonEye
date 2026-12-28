package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable

/** Limits of the zoom in pixels for one unit. A small drawing is not larger than [largestFit] before a zoom. */
@Immutable
internal data class PlaneScales(
    val largestFit: Float,
    val largest: Float,
)
