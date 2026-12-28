package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneStart
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf

private const val PERCENT = 100

// A country is then as large as a phone. The map has nothing to show around a single point that is larger.
private const val POINT_ZOOM = 6.0

/**
 * What Grafana shows first on a [panel] with this size, or null for the whole world. The [layers] have their places by
 * their names. Ported from public/app/plugins/panel/geomap/GeomapPanel.tsx and
 * public/app/plugins/panel/geomap/utils/getLayersExtent.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun MapView.startOf(
    layers: List<Pair<String, List<Offset>>>,
    panel: Size,
): PlaneStart? =
    when (this) {
        is MapView.Place -> {
            val center = GeoPoint(longitude = longitude, latitude = latitude).onPlane()
            val shown =
                Rect(
                    center - (panel / scaleOf(zoom)).run { Offset(x = width / 2, y = height / 2) },
                    panel / scaleOf(zoom),
                )
            PlaneStart(shown.intersect(WHOLE)).takeIf { it.space != WHOLE }
        }

        is MapView.Data -> {
            startOf(layers.filter { (name, _) -> layer == null || name == layer }.flatMap { it.second })
        }
    }

private fun MapView.Data.startOf(places: List<Offset>): PlaneStart? {
    val seen = if (layer != null && isLastOnly) places.takeLast(1) else places
    if (seen.isEmpty()) return null
    val space = boundsOf(seen)
    val margin = padding / PERCENT / 2
    val zoom = maxZoom ?: POINT_ZOOM.takeIf { space.size == Size.Zero }
    return PlaneStart(
        space =
            Rect(
                left = space.left - space.width * margin,
                top = space.top - space.height * margin,
                right = space.right + space.width * margin,
                bottom = space.bottom + space.height * margin,
            ),
        largest = if (zoom == null) Float.POSITIVE_INFINITY else scaleOf(zoom),
    )
}
