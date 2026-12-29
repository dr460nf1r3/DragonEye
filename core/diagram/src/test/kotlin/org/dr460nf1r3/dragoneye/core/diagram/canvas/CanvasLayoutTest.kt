package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Anchor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Side
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.junit.Assert.assertEquals
import org.junit.Test

private val PANEL = Size(width = 400f, height = 300f)
private const val TOLERANCE = 0.01f

/** The upstream tests only have the browser for the places, so the cases are written from its source. */
class CanvasLayoutTest {
    @Test
    fun `a panel has the size of a window with 1600 pixels`() {
        val half = panelSize(GridPosition(x = 0, y = 0, width = 12, height = 8), hasTitle = true)
        val full = panelSize(GridPosition(x = 0, y = 0, width = 24, height = 8), hasTitle = false)

        assertEquals(Size(width = 778f, height = 262f), half)
        assertEquals(Size(width = 1566f, height = 294f), full)
    }

    @Test
    fun `an element keeps its distance from its edge`() {
        assertEquals(rect(left = 20f, top = 10f, width = 100f, height = 50f), placeOf(Anchor.START))
        assertEquals(
            rect(left = 400f - 100 - 30, top = 300f - 50 - 40, width = 100f, height = 50f),
            placeOf(Anchor.END),
        )
        assertEquals(rect(left = 20f, top = 10f, width = 400f - 20 - 30, height = 300f - 10 - 40), placeOf(Anchor.BOTH))
        assertEquals(
            rect(left = 200f - 20 - 50, top = 150f - 10 - 25, width = 100f, height = 50f),
            placeOf(Anchor.CENTER),
        )
        assertEquals(rect(left = 80f, top = 30f, width = 400f * 0.5f, height = 300f * 0.5f), placeOf(Anchor.SCALE))
    }

    @Test
    fun `an element has at least 10 pixels`() {
        val small = Side(length = 1f)

        assertEquals(Size(10f, 10f), CanvasPlace(small, small).within(PANEL).size)
    }

    @Test
    fun `a turned element needs more space`() {
        val turned = Rect(left = 0f, top = 0f, right = 100f, bottom = 50f).turned(degrees = 90f)

        assertEquals(25f, turned.left, TOLERANCE)
        assertEquals(-25f, turned.top, TOLERANCE)
        assertEquals(75f, turned.right, TOLERANCE)
        assertEquals(75f, turned.bottom, TOLERANCE)
    }

    @Test
    fun `the point of a line is a share of the half element, and up is positive`() {
        val element = Rect(left = 100f, top = 100f, right = 200f, bottom = 140f)

        assertEquals(Offset(x = 200f, y = 120f), element.pointAt(x = 1f, y = 0f))
        assertEquals(Offset(x = 150f, y = 100f), element.pointAt(x = 0f, y = 1f))
        assertEquals(Offset(x = 125f, y = 140f), element.pointAt(x = -0.5f, y = -1f))
    }

    private fun placeOf(anchor: Anchor) =
        CanvasPlace(
            horizontal = Side(anchor = anchor, start = 20f, end = 30f, length = 100f),
            vertical = Side(anchor = anchor, start = 10f, end = 40f, length = 50f),
        ).within(PANEL)

    private fun rect(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
    ) = Rect(Offset(x = left, y = top), Size(width, height))
}
