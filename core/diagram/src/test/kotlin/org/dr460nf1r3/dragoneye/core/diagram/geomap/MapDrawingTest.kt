package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.drawingOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneView
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MapDrawingTest {
    /** The two rings of the big country have the same direction. */
    @Test
    fun `a lake is a hole in its country`() {
        val layer = MapLayer("Countries", MapFigure.Shapes("public/$COUNTRIES"))
        val files = SampleFiles(mapOf(COUNTRIES to OUTLINES))
        val scene = drawingOf(panelOf(GeomapContent(listOf(layer))), dataOf(), files).scene as MapScene
        val country = (scene.parts.single() as MapPart.Shapes).shapes.first()
        val image = ImageBitmap(width = 256, height = 256)

        Canvas(image).drawPath(country.path, Paint().apply { color = Color.Red })

        val pixels = image.toPixelMap()
        val (land, lake) =
            listOf(-10.0, 5.0).map { place -> GeoPoint(longitude = place, latitude = place).onPlane() }
        assertEquals(Color.Red, pixels[land.x.toInt(), land.y.toInt()])
        assertEquals(Color.Transparent, pixels[lake.x.toInt(), lake.y.toInt()])
    }

    @Test
    fun `stops that are too near to each other are one`() {
        val stops =
            listOf(0f, 0.4f, 0.9f, 1f, 5f).map { MapTrack.Stop(Offset(x = it, y = 0f), color = null, width = 1f) }
        val window =
            PlaneWindow(
                content = Rect(offset = Offset.Zero, size = Size(width = 256f, height = 256f)),
                size = Size(width = 100f, height = 100f),
                margin = 0f,
                scales = PlaneScales(largestFit = 1f, largest = 9f),
            )
        val place = PlanePlace(PlaneView(center = Offset.Zero, scale = 2f), window, density = 1f)

        val pieces =
            listOf(stops, stops.take(2)).map { near ->
                buildList {
                    MapTrack(near).forEachPiece(place, least = 2f) { from, to -> add(from.at.x to to.at.x) }
                }
            }

        assertEquals(listOf(listOf(0f to 1f, 1f to 5f), listOf(0f to 0f)), pieces)
    }
}
