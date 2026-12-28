package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset

/** The [text] is below the point [at], which is over its middle. */
@Immutable
internal data class PlacedText(
    val text: PlaneText,
    val at: Offset,
)
