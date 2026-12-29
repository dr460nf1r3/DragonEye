package org.dr460nf1r3.dragoneye.core.diagram.geomap

import org.dr460nf1r3.dragoneye.core.dashboard.geo.geohashPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLocation
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.drawingOf
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Ported from public/app/features/geo/utils/location.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
@RunWith(RobolectricTestRunner::class)
class MapPlacesTest {
    private val requests = mutableListOf<String>()
    private val files =
        SampleFiles(mapOf(COUNTRIES to OUTLINES, COUNTRY_TABLE to PLACES), onRequest = requests::add)
    private val hashes = fieldOf("geohash", listOf("9q94r", "dr5rs"))
    private val expected = listOf("9q94r", "dr5rs").map { checkNotNull(geohashPoint(it)).onPlane() }

    @Test
    fun `finds a geohash`() {
        assertEquals(expected, placesOf(MapLocation.Automatic(), hashes))
        assertEquals(expected, placesOf(MapLocation.Geohash("other"), hashes.copy(name = "other")))
    }

    @Test
    fun `finds the coordinates by their usual names`() {
        listOf("lat" to "lon", "latitude" to "longitude", "Lat" to "Lng").forEach { (north, east) ->
            assertEquals(north, expected, placesOf(MapLocation.Automatic(), *coordinates(north, east)))
        }
    }

    @Test
    fun `finds the coordinates that the options name`() {
        val location = MapLocation.Coordinates(latitude = "north", longitude = "east")

        assertEquals(expected, placesOf(location, *coordinates(north = "north", east = "east")))
    }

    @Test
    fun `finds a country in the table of names`() {
        val names = fieldOf("lookup", listOf("FR", "united states", "Atlantis"))
        val paris = -95.712891

        val found = placesOf(MapLocation.Automatic(), names)

        assertEquals(2, found.size)
        assertEquals(128 + paris / 360 * 256, found.last().x.toDouble(), 1e-3)
        assertEquals(found, placesOf(MapLocation.Lookup("state"), names.copy(name = "state")))
        assertEquals(found, placesOf(MapLocation.Lookup(), fieldOf("n", 1, 2, 3), names.copy(name = "state")))
    }

    @Test
    fun `the options win over the usual names`() {
        listOf(
            MapLocation.Coordinates(),
            MapLocation.Geohash(),
            MapLocation.Lookup("missing"),
        ).forEach { location ->
            assertEquals("$location", listOf("Cities: no field has a place"), noticesOf(location, hashes))
        }
        assertEquals(
            listOf("Cities: no field has a place"),
            noticesOf(MapLocation.Automatic(), fieldOf("city", listOf("a"))),
        )
    }

    @Test
    fun `a table of another host is not loaded`() {
        val lookup = MapLocation.Lookup(field = "lookup", gazetteer = "https://places.example.com/table.json")

        val notices = noticesOf(lookup, fieldOf("lookup", listOf("FR")))

        assertEquals("The app loads no map file from places.example.com.", notices.first())
        assertEquals(listOf(COUNTRIES), requests)
    }

    @Test
    fun `a longitude can go around the earth more than one time`() {
        val turned = coordinates(north = "lat", east = "lon", turn = 360.0)

        assertEquals(expected.map { it.y }, placesOf(MapLocation.Automatic(), *turned).map { it.y })
        assertEquals(expected[0].x, placesOf(MapLocation.Automatic(), *turned)[0].x, 1e-3f)
    }

    private fun coordinates(
        north: String,
        east: String,
        turn: Double = 0.0,
    ): Array<Field> {
        val points = listOf("9q94r", "dr5rs").mapNotNull(::geohashPoint)
        return arrayOf(
            fieldOf(north, *points.map { it.latitude }.toTypedArray()),
            fieldOf(east, *points.map { it.longitude + turn }.toTypedArray()),
        )
    }

    private fun placesOf(
        location: MapLocation,
        vararg fields: Field,
    ) = drawing(location, fields.asList()).scene.items.map { it.area.middle }

    private fun noticesOf(
        location: MapLocation,
        vararg fields: Field,
    ) = drawing(location, fields.asList()).notices

    private fun drawing(
        location: MapLocation,
        fields: List<Field>,
    ) = drawingOf(
        panel = panelOf(GeomapContent(listOf(markers().copy(location = location)))),
        data = dataOf(Frame("A", null, fields)),
        files = files,
    )
}
