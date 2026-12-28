package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkRamp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneView
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The window is 200 pixels wide and high, and a cell has 4 pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeatImageTest {
    private val colors = MarkColors(lightColorScheme())
    private val heat =
        MapPart.Heat(
            points = listOf(Offset(x = 100f, y = 100f)),
            weights = listOf(1f),
            radius = 5f,
            blur = 15f,
            ramp = checkNotNull(MarkRamp.named("continuous-YlRd")),
        )

    @Test
    fun `a pan starts with the places beside the window`() {
        val place = placeAt(Offset(x = 100f, y = 100f))

        val area = heat.imageAt(place, colors).area

        assertTrue("$area", place.visible.inflate(50f).run { area.contains(topLeft) && area.contains(bottomRight) })
    }

    @Test
    fun `a place of the map has the same colour in each view`() {
        val views = listOf(Offset(x = 100f, y = 100f), Offset(x = 113.3f, y = 97.1f), Offset(x = 60f, y = 41f))

        val seen = views.map { heat.colorAt(Offset(x = 106f, y = 106f), placeAt(it)) }

        assertEquals("$seen", 1, seen.toSet().size)
        assertTrue("$seen", seen.first().alpha > 0.1f)
    }

    private fun MapPart.Heat.colorAt(
        point: Offset,
        place: PlanePlace,
    ) = imageAt(place, colors).run {
        val share = Offset(x = (point.x - area.left) / area.width, y = (point.y - area.top) / area.height)
        image.toPixelMap()[(share.x * image.width).toInt(), (share.y * image.height).toInt()]
    }

    private fun placeAt(center: Offset): PlanePlace {
        val window =
            PlaneWindow(
                content = Rect(Offset.Zero, Size(width = 400f, height = 400f)),
                size = Size(width = 200f, height = 200f),
                margin = 0f,
                scales = PlaneScales(largestFit = 1f, largest = 8f),
            )
        return PlanePlace(PlaneView(center, scale = 1f), window, density = 1f)
    }
}
