package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneView
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneWindow
import org.junit.Assert.assertEquals
import org.junit.Test

class ShownMarksTest {
    private val window =
        PlaneWindow(
            content = Rect(Offset.Zero, Size(width = 100f, height = 100f)),
            size = Size(width = 100f, height = 100f),
            margin = 0f,
            scales = PlaneScales(largestFit = 1f, largest = 8f),
        )

    @Test
    fun `a mark is there as long as a part of it is on the screen`() {
        val marks = ShownMarks(listOf(markAt(10f), markAt(105f), markAt(300f)))

        assertEquals(listOf(10f, 105f), marks.shownAt(scale = 1f))
        assertEquals(listOf(105f), marks.shownAt(scale = 1f, center = 150f))
    }

    @Test
    fun `a zoom shows the marks that another one covers`() {
        val marks = ShownMarks(listOf(markAt(50f), markAt(50.5f), markAt(50.5f, MarkColor.named("red"))))

        assertEquals(listOf(50f, 50.5f), marks.shownAt(scale = 1f))
        assertEquals(listOf(50f, 50.5f, 50.5f), marks.shownAt(scale = 8f))
    }

    private fun markAt(
        x: Float,
        color: MarkColor = MarkColor.Neutral,
    ) = MapMark(at = Offset(x = x, y = 50f), radius = 5f, color = color)

    private fun ShownMarks.shownAt(
        scale: Float,
        center: Float = 50f,
    ): List<Float> {
        val place = PlanePlace(PlaneView(Offset(x = center, y = 50f), scale), window, density = 1f)
        return buildList { visibleIn(place).forEach { add(it.at.x) } }
    }
}
