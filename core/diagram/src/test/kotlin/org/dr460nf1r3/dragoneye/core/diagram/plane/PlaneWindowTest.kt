package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TOLERANCE = 0.01f

class PlaneWindowTest {
    private val window = windowOf()

    @Test
    fun `the first view shows all content inside of the margin`() {
        assertView(expected = PlaneView(center = Offset(x = 100f, y = 50f), scale = 0.5f), actual = window.fit)
        assertPoint(
            expected = Offset(x = 10f, y = 85f),
            actual = window.toScreen(Offset(x = -100f, y = 0f), window.fit),
        )
        assertPoint(
            expected = Offset(x = 210f, y = 135f),
            actual = window.toScreen(Offset(x = 300f, y = 100f), window.fit),
        )
    }

    @Test
    fun `a single small element does not fill the window`() {
        val small = windowOf(content = Rect(left = 0f, top = 0f, right = 10f, bottom = 10f))

        assertEquals(2f, small.fit.scale, TOLERANCE)
    }

    @Test
    fun `content without a size is in the middle`() {
        val point = windowOf(content = Rect(center = Offset(x = 5f, y = 5f), radius = 0f))

        assertView(expected = PlaneView(center = Offset(x = 5f, y = 5f), scale = 2f), actual = point.fit)
    }

    @Test
    fun `a window without a size still has a scale`() {
        assertTrue(windowOf(size = Size.Zero).fit.scale > 0f)
    }

    @Test
    fun `the point below the fingers stays there during a zoom`() {
        val touch = Offset(x = 60f, y = 110f)
        val before = window.toPlane(touch, window.fit)

        val zoomed = window.zoomed(window.fit, factor = 4f, focus = touch)

        assertEquals(2f, zoomed.scale, TOLERANCE)
        assertPoint(expected = before, actual = window.toPlane(touch, zoomed))
    }

    @Test
    fun `a zoom stops at the largest scale and at the view of all content`() {
        val near = window.zoomed(window.fit, factor = 1000f, focus = Offset(x = 110f, y = 110f))

        assertEquals(8f, near.scale, TOLERANCE)
        assertView(expected = window.fit, actual = window.zoomed(near, factor = 0.0001f, focus = Offset.Zero))
    }

    @Test
    fun `content moves with the finger`() {
        val near = window.zoomed(window.fit, factor = 8f, focus = Offset(x = 110f, y = 110f))

        val moved = window.moved(near, Offset(x = -40f, y = 20f))

        assertPoint(expected = near.center + Offset(x = 10f, y = -5f), actual = moved.center)
    }

    @Test
    fun `the edge of the content cannot leave the edge of the window`() {
        val near = window.zoomed(window.fit, factor = 8f, focus = Offset(x = 110f, y = 110f))

        val end = window.moved(near, Offset(x = -10_000f, y = -10_000f))

        assertPoint(expected = Offset(x = 210f, y = 210f), actual = window.toScreen(Offset(x = 300f, y = 100f), end))
    }

    @Test
    fun `content that is smaller than the window stays in the middle`() {
        assertView(expected = window.fit, actual = window.moved(window.fit, Offset(x = 500f, y = 500f)))
    }

    @Test
    fun `the visible part has the edges of the window`() {
        val visible = window.visible(window.fit)

        assertEquals(-120f, visible.left, TOLERANCE)
        assertEquals(320f, visible.right, TOLERANCE)
        assertEquals(-170f, visible.top, TOLERANCE)
    }

    private fun assertView(
        expected: PlaneView,
        actual: PlaneView,
    ) {
        assertPoint(expected = expected.center, actual = actual.center)
        assertEquals(expected.scale, actual.scale, TOLERANCE)
    }

    private fun assertPoint(
        expected: Offset,
        actual: Offset,
    ) {
        assertEquals(expected.x, actual.x, TOLERANCE)
        assertEquals(expected.y, actual.y, TOLERANCE)
    }

    private fun windowOf(
        content: Rect = Rect(left = -100f, top = 0f, right = 300f, bottom = 100f),
        size: Size = Size(width = 220f, height = 220f),
    ) = PlaneWindow(
        content = content,
        size = size,
        margin = 10f,
        scales = PlaneScales(largestFit = 2f, largest = 8f),
    )
}
