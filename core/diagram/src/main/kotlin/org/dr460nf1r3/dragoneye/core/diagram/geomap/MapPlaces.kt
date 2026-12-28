package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.geo.geohashPoint
import org.dr460nf1r3.dragoneye.core.dashboard.geo.pointOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLocation
import org.dr460nf1r3.dragoneye.core.diagram.dimension.find
import org.dr460nf1r3.dragoneye.core.diagram.dimension.firstWithTexts
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt

private val LATITUDES = setOf("latitude", "lat")
private val LONGITUDES = setOf("longitude", "lon", "lng")
private val HASHES = setOf("geohash")
private val LOOKUPS = setOf("lookup")

/**
 * The place of each row, or null if no field has one.
 * Ported from public/app/features/geo/utils/location.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal suspend fun ShownFrame.placesBy(
    location: MapLocation,
    files: MapFiles,
): List<GeoPoint?>? =
    when (location) {
        is MapLocation.Coordinates -> {
            coordinates(latitude = find(location.latitude), longitude = find(location.longitude))
        }

        is MapLocation.Geohash -> {
            find(location.field)?.places(::geohashPoint)
        }

        is MapLocation.Lookup -> {
            lookup(if (location.field == null) firstWithTexts else find(location.field), location.gazetteer, files)
        }

        is MapLocation.Automatic -> {
            coordinates(latitude = named(LATITUDES), longitude = named(LONGITUDES))
                ?: named(HASHES)?.places(::geohashPoint)
                ?: lookup(named(LOOKUPS), location.gazetteer, files)
        }
    }

private fun coordinates(
    latitude: ShownField?,
    longitude: ShownField?,
): List<GeoPoint?>? {
    if (latitude == null || longitude == null) return null
    val (north, east) = latitude.field.column to longitude.field.column
    return List(north.size) { row -> pointOf(longitude = east.cellAt(row), latitude = north.cellAt(row)) }
}

private suspend fun lookup(
    names: ShownField?,
    gazetteer: String?,
    files: MapFiles,
): List<GeoPoint?>? = names?.let { files.gazetteer(gazetteer) }?.let { table -> names.places(table::placeOf) }

private fun ShownField.places(placeOf: (String) -> GeoPoint?): List<GeoPoint?> =
    List(field.column.size) { row -> placeOf(plainAt(row)) }

private fun ShownFrame.named(names: Set<String>): ShownField? =
    fields.firstOrNull { it.field.name.lowercase() in names || it.name in names }
