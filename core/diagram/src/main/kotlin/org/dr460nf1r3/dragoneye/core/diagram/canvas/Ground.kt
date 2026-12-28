package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.graphics.Color

/** What is behind a text. The colours of an image are not known, so a text there needs its own area. */
internal data class Ground(
    val color: Color,
    val isImage: Boolean,
) {
    val plate: Color get() = if (isImage) color else Color.Unspecified
}
