package org.dr460nf1r3.dragoneye.core.chart.event

import org.junit.Assert.assertEquals
import org.junit.Test

private const val MINIMUM = 5f

/**
 * Ported from `getAnnoRegionBoxStyle` in `public/app/plugins/panel/timeseries/plugins/utils.test.ts` of Grafana 13.4.0
 * (AGPL-3.0-only). The upstream function gives the width and the minimum width, and this one the larger of them.
 */
class RegionBoxTest {
    @Test
    fun `narrow region applies min width and centers`() {
        assertEquals(RegionBox(left = 98.5f, width = MINIMUM), box(left = 100f, right = 102f))
    }

    @Test
    fun `region with width less than threshold`() {
        assertEquals(RegionBox(left = 99.5f, width = MINIMUM), box(left = 100f, right = 104f))
    }

    @Test
    fun `enough has no min width`() {
        assertEquals(RegionBox(left = 100f, width = 5f), box(left = 100f, right = 105f))
    }

    @Test
    fun `clamps left to 0 when shift would be negative`() {
        assertEquals(RegionBox(left = 0f, width = MINIMUM), box(left = 2f, right = 3f))
    }

    @Test
    fun `clamps right edge to plot width before measuring width`() {
        assertEquals(RegionBox(left = 596.5f, width = MINIMUM), box(left = 598f, right = 700f))
    }

    private fun box(
        left: Float,
        right: Float,
    ) = regionBox(plotWidth = 600f, left = left, right = right, minimum = MINIMUM)
}
