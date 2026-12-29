package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

private const val TOLERANCE = 0.01f

/** The numbers come from public/app/plugins/panel/canvas/components/connections/ConnectionSVG.tsx of Grafana 13.4.0. */
class CanvasLineTest {
    private val right = Offset(x = 0f, y = 0f)
    private val corner = Offset(x = 100f, y = 0f)
    private val down = Offset(x = 100f, y = 100f)

    @Test
    fun `a line without corners is straight`() {
        assertEquals(listOf(right, down), roundedLine(listOf(right, down), radius = 20f))
        assertEquals(listOf(right, corner, down), roundedLine(listOf(right, corner, down), radius = 0f))
    }

    @Test
    fun `a corner has the radius of the options`() {
        val line = roundedLine(listOf(right, corner, down), radius = 20f)

        assertNear(expected = Offset(x = 80f, y = 0f), actual = line[1])
        assertNear(expected = Offset(x = 100f, y = 20f), actual = line[line.size - 2])
        assertNear(expected = Offset(x = 95f, y = 5f), actual = line[line.size / 2])
        assertEquals(listOf(right, down), listOf(line.first(), line.last()))
    }

    @Test
    fun `a corner takes at most half of a short piece`() {
        val line = roundedLine(listOf(right, corner, Offset(x = 100f, y = 30f)), radius = 200f)

        assertNear(expected = Offset(x = 85f, y = 0f), actual = line[1])
        assertNear(expected = Offset(x = 100f, y = 15f), actual = line[line.size - 2])
    }

    @Test
    fun `corners are shares of the way that the line first had`() {
        val first = right to Offset(x = 200f, y = 100f)

        val line =
            bentLine(
                start = right,
                end = Offset(x = 400f, y = 100f),
                corners = listOf(Offset(x = 0.5f, y = 0.2f)),
                first = first,
            )

        assertEquals(listOf(right, Offset(x = 100f, y = 20f), Offset(x = 400f, y = 100f)), line)
    }

    private fun assertNear(
        expected: Offset,
        actual: Offset,
    ) = assertTrue("$expected $actual", abs((expected - actual).getDistance()) < TOLERANCE)
}
