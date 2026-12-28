package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeoJsonTest {
    private val line = listOf(GeoPoint(longitude = 1.0, latitude = 2.0), GeoPoint(longitude = 3.0, latitude = 4.0))

    @Test
    fun `reads each type of geometry`() {
        val shapes =
            mapOf(
                """{"type": "Point", "coordinates": [1, 2, 100]}""" to GeoShape.Points(line.take(1)),
                """{"type": "MultiPoint", "coordinates": [[1, 2], [3, 4]]}""" to GeoShape.Points(line),
                """{"type": "LineString", "coordinates": [[1, 2], [3, 4]]}""" to GeoShape.Lines(listOf(line)),
                """{"type": "MultiLineString", "coordinates": [[[1, 2], [3, 4]]]}""" to GeoShape.Lines(listOf(line)),
                """{"type": "Polygon", "coordinates": [[[1, 2], [3, 4]]]}""" to GeoShape.Areas(listOf(listOf(line))),
                """{"type": "MultiPolygon", "coordinates": [[[[1, 2], [3, 4]], []]]}""" to
                    GeoShape.Areas(listOf(listOf(line, emptyList()))),
            )

        val features = GeoFiles.features(collection(*shapes.keys.map(::feature).toTypedArray())).orEmpty()

        assertEquals(shapes.values.toList(), features.map { it.shape })
    }

    @Test
    fun `reads the ID and the values of the properties`() {
        val file =
            collection(
                """
                {"type": "Feature", "id": 7, "geometry": {"type": "Point", "coordinates": [1, 2]},
                 "properties": {"name": "Spree", "length": 400, "open": true, "note": null, "more": {}}}
                """.trimIndent(),
            )

        val feature = GeoFiles.features(file).orEmpty().single()

        assertEquals("7", feature.id)
        assertEquals(
            mapOf(
                "name" to CellValue.Text("Spree"),
                "length" to CellValue.Number(400.0),
                "open" to CellValue.Flag(true),
                "note" to CellValue.Missing,
                "more" to CellValue.Missing,
            ),
            feature.properties,
        )
    }

    @Test
    fun `leaves out a feature that has no place`() {
        val file = collection(feature("null"), feature("""{"type": "GeometryCollection", "geometries": []}"""), "1")

        assertEquals(emptyList<GeoFeature>(), GeoFiles.features(file))
        assertNull(GeoFiles.features("""{"type": "Topology"}"""))
        assertNull(GeoFiles.features("no JSON"))
    }
}
