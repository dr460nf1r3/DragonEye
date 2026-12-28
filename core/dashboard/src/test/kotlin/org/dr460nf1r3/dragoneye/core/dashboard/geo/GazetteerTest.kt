package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NEAR = 1e-6

/**
 * The tables that name places.
 *
 * Most cases are ported from public/app/features/geo/gazetteer/gazetteer.test.ts and
 * public/app/features/geo/gazetteer/worldmap.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class GazetteerTest {
    @Test
    fun `finds a feature by its ID and by a property with a code`() {
        val table =
            tableOf(
                collection(
                    """{"type": "Feature", "id": "A", "geometry": ${point(0, 0)}, "properties": {"hello": "A"}}""",
                    feature(geometry = point(1, 1), properties = """{"some_code": "B", "hello": "b"}"""),
                    feature(geometry = point(2, 2), properties = """{"an_id": "C", "hello": "c"}"""),
                ),
            )

        assertEquals(listOf(0, 1, 2, null), listOf("A", "B", "C", "hello").map(table::rowOf))
        assertEquals(GeoPoint(longitude = 1.0, latitude = 1.0), table.placeOf("B"))
        assertEquals(listOf("id", "hello", "some_code", "an_id"), table.fields.map { it.name })
    }

    @Test
    fun `finds the airports of Grafana by both codes`() {
        val airport =
            feature(
                geometry = """{"type": "Point", "coordinates": [-94.715915, 39.297896]}""",
                properties = """{"iata_code": "MCI", "icao_code": "KMCI", "name": "Kansas City International"}""",
            )

        val table = tableOf(collection(airport))

        assertEquals(table.placeOf("MCI"), table.placeOf("KMCI"))
        assertEquals(GeoPoint(longitude = -94.715915, latitude = 39.297896), table.placeOf("MCI"))
        assertNull(table.placeOf("Kansas City International"))
    }

    @Test
    fun `finds a country by its name and by each of its codes`() {
        val table =
            tableOf(
                """
                [
                    {"keys": ["FR", "FRA"], "latitude": 46.227638, "longitude": 2.213749, "name": "France"},
                    {"key": "US", "latitude": 37.09024, "longitude": -95.712891, "name": "United States"}
                ]
                """.trimIndent(),
            )

        assertEquals(listOf(0, 0, 0, 1), listOf("FR", "fra", "France", "united states").map(table::rowOf))
        assertEquals(
            listOf(
                "id" to Column.Texts(listOf("FR", "US")),
                "name" to Column.Texts(listOf("France", "United States")),
                "lng" to Column.Numbers(listOf(2.213749, -95.712891)),
                "lat" to Column.Numbers(listOf(46.227638, 37.09024)),
            ),
            table.fields.map { it.name to it.column },
        )
    }

    @Test
    fun `reads the place from each name of the coordinates`() {
        val names = listOf("LAT" to "LON", "LATITUTE" to "LONGITUE", "lat" to "lng", "LAT" to "LONG")

        val places = names.map { (north, east) -> tableOf("""[{"id": "a", "$north": 12, "$east": 34}]""").placeOf("a") }

        assertEquals(List(names.size) { GeoPoint(longitude = 34.0, latitude = 12.0) }, places)
    }

    @Test
    fun `reads the place from a geohash`() {
        assertEquals(geohashPoint("9q8yy"), tableOf("""[{"id": "g", "geohash": "9q8yy"}]""").placeOf("g"))
    }

    @Test
    fun `an area has its place in the middle of the map that it covers`() {
        val area = """{"type": "Polygon", "coordinates": [[[0, 0], [10, 0], [10, 60], [0, 0]]]}"""

        val place =
            checkNotNull(tableOf(collection(feature(geometry = area, properties = """{"id": "x"}"""))).placeOf("x"))

        assertEquals(5.0, place.longitude, NEAR)
        assertEquals((Mercator.yOf(0.0) + Mercator.yOf(60.0)) / 2, Mercator.yOf(place.latitude), NEAR)
    }

    @Test
    fun `a table without a key uses its first text`() {
        val place = """"lat": 1, "lon": 1"""

        assertEquals(0, tableOf("""[{"place": "P", $place}]""").rowOf("P"))
        assertNull(tableOf("""[{"label": "L", "some_code": "B", $place}]""").rowOf("L"))
        assertNull(tableOf("""[{"label": "L", "UID": "u1", $place}]""").rowOf("L"))
    }

    @Test
    fun `another file is no table`() {
        listOf("", "{", "[]", "{}", "[1, 2]", """{"type": "FeatureCollection"}""").forEach { file ->
            assertNull(file, GeoFiles.gazetteer(file)?.rowOf("1"))
        }
    }

    @Test
    fun `an address of a table of Grafana leads to its own server`() {
        val addresses =
            mapOf(
                null to "gazetteer/countries.json",
                "" to "gazetteer/countries.json",
                "public/gazetteer/usa-states.json" to "gazetteer/usa-states.json",
                "/grafana/public/build/gazetteer/airports.geojson" to "gazetteer/airports.geojson",
                "https://assets.example.com/13.4.0/public/build/gazetteer/countries.json" to "gazetteer/countries.json",
                "public/gazetteer/custom.json" to "gazetteer/custom.json",
                "https://example.com/my-gazetteer.json" to "https://example.com/my-gazetteer.json",
            )

        assertEquals(addresses, addresses.mapValues { (address, _) -> GeoFiles.gazetteerPath(address) })
    }

    private fun tableOf(file: String): Gazetteer =
        checkNotNull(GeoFiles.gazetteer(file.trimIndent())) { "The file is no table" }

    private fun point(
        longitude: Int,
        latitude: Int,
    ) = """{"type": "Point", "coordinates": [$longitude, $latitude]}"""
}
