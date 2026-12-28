package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** One unit of the plane is one pixel and one dp, and the point 0, 0 is in the middle at 50, 50. */
class PlaneAreaTest {
    private val place = placeOf(PlaneView(Offset.Zero, scale = 1f))

    @Test
    fun `a touch inside of an element finds it`() {
        val items = listOf(itemOf("near", PlaneArea.Disc(Offset(x = -20f, y = 0f), radius = 10f)))

        assertEquals("near", items.itemAt(Offset(x = 35f, y = 50f), place)?.id)
    }

    @Test
    fun `a small element has a target of 48 dp`() {
        assertReach(PlaneArea.Mark(Offset.Zero, radius = 2f))
    }

    @Test
    fun `a large element has no more space around it`() {
        val items = listOf(itemOf("box", PlaneArea.Box(Rect(left = -60f, top = -30f, right = 0f, bottom = 30f))))

        assertNull(items.itemAt(Offset(x = 52f, y = 50f), place))
    }

    @Test
    fun `the nearest of two small elements gets the touch`() {
        val items =
            listOf(
                itemOf("left", PlaneArea.Mark(Offset(x = -10f, y = 0f), radius = 1f)),
                itemOf("right", PlaneArea.Mark(Offset(x = 10f, y = 0f), radius = 1f)),
            )

        assertEquals("left", items.itemAt(Offset(x = 48f, y = 50f), place)?.id)
        assertEquals("right", items.itemAt(Offset(x = 52f, y = 50f), place)?.id)
    }

    @Test
    fun `the upper one of two elements at the same place gets the touch`() {
        val box = PlaneArea.Box(Rect(left = -30f, top = -30f, right = 30f, bottom = 30f))
        val items = listOf(itemOf("below", box), itemOf("above", box))

        assertEquals("above", items.itemAt(Offset(x = 50f, y = 50f), place)?.id)
    }

    @Test
    fun `an element below the finger wins over a line next to it`() {
        val items =
            listOf(
                itemOf("node", PlaneArea.Disc(Offset.Zero, radius = 20f)),
                itemOf("edge", PlaneArea.Line(listOf(Offset(x = 0f, y = 22f), Offset(x = 60f, y = 22f)))),
            )

        assertEquals("node", items.itemAt(Offset(x = 50f, y = 65f), place)?.id)
        assertEquals("edge", items.itemAt(Offset(x = 100f, y = 70f), place)?.id)
    }

    @Test
    fun `a line ends at its last point`() {
        assertReach(PlaneArea.Line(listOf(Offset(x = -40f, y = 0f), Offset.Zero)))
    }

    @Test
    fun `a mark keeps its size and an area grows with the zoom`() {
        val near = placeOf(PlaneView(Offset.Zero, scale = 4f))

        assertNull(
            listOf(itemOf("mark", PlaneArea.Mark(Offset.Zero, radius = 10f))).itemAt(Offset(x = 80f, y = 50f), near),
        )
        assertEquals(
            "disc",
            listOf(itemOf("disc", PlaneArea.Disc(Offset.Zero, radius = 10f)))
                .itemAt(Offset(x = 80f, y = 50f), near)
                ?.id,
        )
    }

    private fun placeOf(view: PlaneView) =
        PlanePlace(
            view = view,
            window =
                PlaneWindow(
                    content = Rect(Offset.Zero, radius = 40f),
                    size = Size(width = 100f, height = 100f),
                    margin = 0f,
                    scales = PlaneScales(largestFit = 1f, largest = 8f),
                ),
            density = 1f,
        )

    // The middle of the plane is at (50, 50), and 24 dp are to the right of it.
    private fun assertReach(area: PlaneArea) {
        val items = listOf(itemOf("small", area))

        assertEquals("small", items.itemAt(Offset(x = 73f, y = 50f), place)?.id)
        assertNull(items.itemAt(Offset(x = 75f, y = 50f), place))
    }

    private fun itemOf(
        id: String,
        area: PlaneArea,
    ) = PlaneItem(id = id, title = id, facts = emptyList(), area = area)
}
