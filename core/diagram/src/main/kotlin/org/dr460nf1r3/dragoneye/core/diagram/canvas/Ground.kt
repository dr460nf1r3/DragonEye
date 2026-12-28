package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors

/**
 * What is behind a text. The colours of an image are not known, so a text there needs its own area. The surface of the
 * panel stands for null.
 */
internal data class Ground(
    val fill: MarkColor? = null,
    val isImage: Boolean = false,
)

internal fun Ground.colorIn(colors: MarkColors): Color = if (fill == null) colors.surface else colors.areaOf(fill)

/** The colour of the area that a text needs. */
internal fun Ground.plateIn(colors: MarkColors): Color = if (isImage) colorIn(colors) else Color.Unspecified

internal fun groundOf(below: DrawnElement?): Ground =
    if (below ==
        null
    ) {
        Ground()
    } else {
        Ground(fill = below.fill.takeIf { below.image == null }, isImage = below.image != null)
    }
