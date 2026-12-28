package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.math.CategoryPlaces
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Six categories in a plot with a width of 600, so that each one has 100 pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CategoryPlaceLabelsTest {
    @Test
    fun `each category has a label if there is space`() {
        assertEquals(listOf("a", "b", "c", "d", "e", "f"), labels())
    }

    @Test
    fun `the dashboard can ask for a larger distance`() {
        assertEquals(listOf("a", "c", "e"), labels(distance = 150))
        assertEquals(listOf("a", "c", "e"), labels(distance = -150))
    }

    @Test
    fun `the labels can count from the last category`() {
        assertEquals(listOf("b", "d", "f"), labels(distance = 150, isFromEnd = true))
    }

    private fun labels(
        distance: Int = 0,
        isFromEnd: Boolean = false,
    ): List<String> {
        val places = CategoryPlaces(count = 6)
        val names = listOf("a", "b", "c", "d", "e", "f")
        val frame = PlotFrame(Rect(left = 0f, top = 0f, right = 600f, bottom = 10f), places.window)
        return CategoryPlaceLabels(places = places, names = names, distance = distance, isFromEnd = isFromEnd)
            .labelsOf(frame = frame, text = plotText(), width = 600f)
            .map { (_, label) -> label.layoutInput.text.text }
    }
}
