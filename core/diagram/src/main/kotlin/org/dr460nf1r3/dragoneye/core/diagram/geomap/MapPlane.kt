package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.geo.Mercator
import kotlin.math.pow

/** The pixels of the world at the zoom level 0 of Grafana. */
internal const val WORLD: Float = 256f
internal val WHOLE = Rect(Offset.Zero, Size(width = WORLD, height = WORLD))
private const val HALF_TURN = 180.0
private const val LARGEST_ZOOM = 30.0

/** The dp for one unit of the plane at a zoom level of Grafana. */
internal fun scaleOf(zoom: Double): Float =
    2.0.pow(zoom.coerceIn(minimumValue = 0.0, maximumValue = LARGEST_ZOOM)).toFloat()

internal fun GeoPoint.onPlane(): Offset {
    val turned =
        if (longitude in
            -HALF_TURN..HALF_TURN
        ) {
            longitude
        } else {
            (longitude + HALF_TURN).mod(2 * HALF_TURN) - HALF_TURN
        }
    return Offset(x = (Mercator.xOf(turned) * WORLD).toFloat(), y = (Mercator.yOf(latitude) * WORLD).toFloat())
}
