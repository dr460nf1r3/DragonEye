package org.dr460nf1r3.dragoneye.feature.dashboards.layout

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.feature.dashboards.STAT
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelBandTest {
    private val stat1 = panel("stat 1", grid = GridPosition(x = 0, y = 0, width = 6, height = 2), content = STAT)
    private val stat2 = panel("stat 2", grid = GridPosition(x = 6, y = 0, width = 6, height = 4), content = STAT)
    private val tall = panel("tall", grid = GridPosition(x = 12, y = 0, width = 12, height = 8))
    private val low = panel("low", grid = GridPosition(x = 0, y = 4, width = 12, height = 4))
    private val table = panel("table", grid = GridPosition(x = 0, y = 8, width = 24, height = 30))
    private val panels = listOf(table, low, tall, stat2, stat1)

    @Test
    fun `one column has the reading order and heights that a phone can show`() {
        assertEquals(
            listOf("stat 1" to 4, "stat 2" to 4, "tall" to 8, "low" to 7, "table" to 14),
            bandsOf(panels, PanelArrangement.ONE_COLUMN).map { band ->
                val (panel) = band.panels.single()
                panel.title to band.height
            },
        )
    }

    @Test
    fun `two columns pair the narrow panels and give a wide or a last one the full width`() {
        val last = panel("last", grid = GridPosition(x = 0, y = 40, width = 6, height = 4))

        val bands = bandsOf(panels + last, PanelArrangement.TWO_COLUMNS)

        assertEquals(
            listOf(listOf("stat 1", "stat 2"), listOf("tall", "low"), listOf("table"), listOf("last")),
            bands.map { band -> band.panels.map { it.panel.title } },
        )
        assertEquals(listOf(2, 2, 1, 1), bands.map { it.columns })
    }

    @Test
    fun `a wide panel after one narrow panel keeps the order`() {
        val bands = bandsOf(listOf(stat1, table, low), PanelArrangement.TWO_COLUMNS)

        assertEquals(listOf("stat 1", "low", "table"), bands.flatMap { it.panels }.map { it.panel.title })
    }

    @Test
    fun `the grid keeps a high panel next to two low ones`() {
        val (first, second) = bandsOf(panels, PanelArrangement.GRID)

        assertEquals(listOf("stat 1", "stat 2", "tall", "low"), first.panels.map { it.panel.title })
        assertEquals(8, first.height)
        assertEquals(PlacedPanel(panel = low, x = 0, y = 4, width = 12, height = 4), first.panels.last())
        assertEquals(PlacedPanel(panel = table, x = 0, y = 0, width = 24, height = 30), second.panels.single())
    }

    @Test
    fun `the grid keeps two low panels next to a high one that comes first`() {
        val high = panel("high", grid = GridPosition(x = 0, y = 0, width = 12, height = 8))
        val upper = panel("upper", grid = GridPosition(x = 12, y = 0, width = 12, height = 4))
        val lower = panel("lower", grid = GridPosition(x = 12, y = 4, width = 12, height = 4))

        val band = bandsOf(listOf(high, upper, lower), PanelArrangement.GRID).single()

        assertEquals(listOf(0, 0, 4), band.panels.map { it.y })
    }
}
