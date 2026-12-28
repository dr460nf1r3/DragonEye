package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeastColumnWidthTest {
    @Test
    fun `a heatmap asks for few columns, unless it needs all values to count them`() {
        assertEquals(4, HeatmapContent().leastColumnWidth)
        assertNull(HeatmapContent(HeatmapContent.Calculation()).leastColumnWidth)
    }
}
