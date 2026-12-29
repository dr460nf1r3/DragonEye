package org.dr460nf1r3.dragoneye.core.dashboard.geo

/** The geometry of a [GeoFeature]. */
public sealed interface GeoShape {
    public val points: List<GeoPoint>

    public data class Points(
        override val points: List<GeoPoint>,
    ) : GeoShape

    public data class Lines(
        val lines: List<List<GeoPoint>>,
    ) : GeoShape {
        override val points: List<GeoPoint> get() = lines.flatten()
    }

    /** Each area has an outer ring, and then the rings of its holes. */
    public data class Areas(
        val areas: List<List<List<GeoPoint>>>,
    ) : GeoShape {
        override val points: List<GeoPoint> get() = areas.flatMap { it.flatten() }
    }
}

/** The middle of the space that the shape takes on a map. */
public val GeoShape.middle: GeoPoint?
    get() {
        val points = points
        if (points.size <= 1) return points.firstOrNull()
        val heights = points.map { Mercator.yOf(it.latitude) }
        return GeoPoint(
            longitude = (points.minOf { it.longitude } + points.maxOf { it.longitude }) / 2,
            latitude = Mercator.latitudeOf((heights.min() + heights.max()) / 2),
        )
    }
