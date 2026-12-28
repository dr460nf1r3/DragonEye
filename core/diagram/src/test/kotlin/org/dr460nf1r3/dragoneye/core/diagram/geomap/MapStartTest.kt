package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NEAR = 0.01f

/**
 * Some cases are ported from public/app/plugins/panel/geomap/utils/getLayersExtent.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class MapStartTest {
    private val panel = Size(width = 800f, height = 400f)
    private val cars = "Cars" to listOf(Offset(x = 10f, y = 20f), Offset(x = 30f, y = 60f))
    private val ships = "Ships" to listOf(Offset(x = 100f, y = 100f))

    @Test
    fun `a place shows what Grafana shows in its panel`() {
        val start = MapView.Place(longitude = 0.0, latitude = 0.0, zoom = 3.0).startOf(emptyList(), panel)

        assertEquals(Rect(left = 78f, top = 103f, right = 178f, bottom = 153f), start?.space)
    }

    @Test
    fun `a place far away only shows what the map has`() {
        val start = MapView.Place(zoom = 1.0).startOf(emptyList(), panel)

        assertEquals(Rect(left = 0f, top = 28f, right = 256f, bottom = 228f), start?.space)
        assertNull(MapView.Place(zoom = 0.0).startOf(emptyList(), Size(width = 800f, height = 800f)))
    }

    @Test
    fun `the data of all layers, of one layer or its last point is visible`() {
        assertSpace(Rect(left = 10f, top = 20f, right = 100f, bottom = 100f), MapView.Data(padding = 0f))
        assertSpace(Rect(left = 10f, top = 20f, right = 30f, bottom = 60f), MapView.Data("Cars", padding = 0f))
        assertSpace(
            Rect(left = 30f, top = 60f, right = 30f, bottom = 60f),
            MapView.Data("Cars", isLastOnly = true, padding = 0f),
        )
    }

    @Test
    fun `the data has a margin`() {
        assertSpace(Rect(left = 9f, top = 18f, right = 31f, bottom = 62f), MapView.Data("Cars", padding = 10f))
    }

    @Test
    fun `the largest zoom of the options counts, and a single point does not fill the map`() {
        assertEquals(8f, MapView.Data(maxZoom = 3.0).startOf(listOf(cars), panel)?.largest)
        assertEquals(Float.POSITIVE_INFINITY, MapView.Data().startOf(listOf(cars), panel)?.largest)
        assertEquals(64f, MapView.Data().startOf(listOf(ships), panel)?.largest)
    }

    @Test
    fun `two places on one latitude or longitude are not a single point`() {
        val places = listOf(Offset(x = 137.2f, y = 84f), Offset(x = 137.3f, y = 84f))

        assertEquals(Float.POSITIVE_INFINITY, MapView.Data().startOf(listOf("Row" to places), panel)?.largest)
        val turned = places.map { Offset(x = it.y, y = it.x) }
        assertEquals(Float.POSITIVE_INFINITY, MapView.Data().startOf(listOf("Row" to turned), panel)?.largest)
        assertEquals(64f, MapView.Data().startOf(listOf("Row" to places.map { places.first() }), panel)?.largest)
    }

    @Test
    fun `a layer without data shows the whole map`() {
        assertNull(MapView.Data("Planes").startOf(listOf(cars), panel))
    }

    private fun assertSpace(
        expected: Rect,
        view: MapView,
    ) {
        val space = checkNotNull(view.startOf(listOf(cars, ships), panel)).space
        listOf(Rect::left, Rect::top, Rect::right, Rect::bottom).forEach { side ->
            assertEquals("$space", side(expected), side(space), NEAR)
        }
    }
}
