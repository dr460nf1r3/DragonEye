package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLocation
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView
import org.junit.Assert.assertEquals
import org.junit.Test

class MapViewOptionsTest {
    @Test
    fun `reads each way to find a place`() {
        val table = "public/gazetteer/airports.geojson"
        val locations =
            mapOf(
                """{"mode": "auto"}""" to MapLocation.Automatic(),
                """{"gazetteer": "$table"}""" to MapLocation.Automatic(table),
                """{"mode": "coords"}""" to MapLocation.Coordinates(),
                """{"mode": "geohash", "geohash": "hash"}""" to MapLocation.Geohash("hash"),
                """{"mode": "lookup", "lookup": "code", "gazetteer": "$table"}""" to
                    MapLocation.Lookup(field = "code", gazetteer = table),
            )

        assertEquals(
            locations.values.toList(),
            locations.keys.map { geomapOf(json("""{"layers": [{"location": $it}]}""")).layers.single().location },
        )
    }

    @Test
    fun `reads the first view`() {
        val views =
            mapOf(
                "{}" to MapView.Place(),
                """{"id": "zero", "lat": 5, "lon": 5, "zoom": 3}""" to MapView.Place(zoom = 3.0),
                """{"id": "europe", "zoom": 4}""" to MapView.Place(longitude = 14.0, latitude = 46.0, zoom = 4.0),
                """{"id": "coords", "lat": 52.5, "lon": 13.4, "zoom": 9.5}""" to
                    MapView.Place(longitude = 13.4, latitude = 52.5, zoom = 9.5),
                """{"id": "fit", "zoom": 6, "padding": 10}""" to MapView.Data(maxZoom = 6.0, padding = 10f),
                """{"id": "fit", "allLayers": false, "layer": "Cars", "lastOnly": true, "maxZoom": 8}""" to
                    MapView.Data(layer = "Cars", isLastOnly = true, maxZoom = 8.0),
            )

        assertEquals(
            views.values.toList(),
            views.keys.map { geomapOf(json("""{"view": $it}""")).view },
        )
    }

    @Test
    fun `knows the base map that the dashboard asks for`() {
        val maps = listOf("{}", """{"type": "default"}""", """{"type": "osm-standard"}""")

        assertEquals(
            listOf(null, null, "osm-standard"),
            maps.map { geomapOf(json("""{"basemap": $it}""")).baseMap },
        )
    }
}
