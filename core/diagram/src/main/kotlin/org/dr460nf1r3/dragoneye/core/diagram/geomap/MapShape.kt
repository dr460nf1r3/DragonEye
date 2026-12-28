package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor

/** An area or a line of a file. The [lineWidth] is in dp, and a color of null is transparent. */
@Immutable
internal data class MapShape(
    val path: Path,
    val bounds: Rect,
    val isArea: Boolean,
    val color: MarkColor?,
    val opacity: Float,
    val lineWidth: Float,
)
