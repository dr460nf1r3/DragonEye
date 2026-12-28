package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform

/** Draws in units of the plane. A path or an effect in these units stays the same for each part of the plane. */
internal inline fun DrawScope.onPlane(
    place: PlanePlace,
    draw: DrawScope.() -> Unit,
) {
    val corner = place.toScreen(Offset.Zero)
    withTransform({
        translate(left = corner.x, top = corner.y)
        scale(scaleX = place.view.scale, scaleY = place.view.scale, pivot = Offset.Zero)
    }) { draw() }
}
