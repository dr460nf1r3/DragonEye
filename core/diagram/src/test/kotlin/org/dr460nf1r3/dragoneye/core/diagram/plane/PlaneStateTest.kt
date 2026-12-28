package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaneStateTest {
    @Test
    fun `the limits of the scale are the same size on each screen`() {
        val limits =
            listOf(1f, 3f).map { density ->
                val state = PlaneState()
                state.size = Size(width = 400f * density, height = 800f * density)
                state.show(SampleScene(), Density(density))
                state.window.scales.run { listOf(largestFit, largest) }
            }

        assertEquals(limits.first().map { it * 3 }, limits.last())
    }
}
