package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** An [image] for an [area] of a plane. It moves and grows with the plane until there is one for the new view. */
@Immutable
internal class PlaneImage(
    val area: Rect,
    val image: ImageBitmap,
) {
    fun DrawScope.draw(place: PlanePlace) {
        val corner = place.toScreen(area.topLeft)
        val space = area.size * place.view.scale
        drawImage(
            image = image,
            dstOffset = IntOffset(x = corner.x.roundToInt(), y = corner.y.roundToInt()),
            dstSize = IntSize(width = space.width.roundToInt(), height = space.height.roundToInt()),
            filterQuality = FilterQuality.Low,
        )
    }
}
