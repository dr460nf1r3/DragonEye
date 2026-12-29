package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.test.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class RepeatPositionTest {
    private val five = optionsOf("a", "b", "c", "d", "e")
    private val source = panel("1", repeat = "server", grid = place(x = 6, y = 2, width = 6, height = 10))
    private val below = panel("2", grid = place(x = 0, y = 12, width = 12, height = 4))

    @Test
    fun `copies next to each other fill the width of the grid`() {
        val two = place(rowOf(source), optionsOf("a", "b"))

        assertEquals(
            listOf(place(x = 0, y = 2, width = 12, height = 10), place(x = 12, y = 2, width = 12, height = 10)),
            two,
        )
    }

    @Test
    fun `a full row continues in the next one and moves the panels below`() {
        val places = place(rowOf(source.with(perRow = 2), below), five)

        val expected = listOf(0 to 2, 12 to 2, 0 to 12, 12 to 12, 0 to 22, 0 to 32)
        assertEquals(expected, places.map { it.x to it.y })
        assertEquals(setOf(12), places.map { it.width }.toSet())
    }

    @Test
    fun `copies below each other keep their width`() {
        val beside = panel("3", grid = place(x = 12, y = 2, width = 12, height = 10))

        val places = place(rowOf(source.with(isVertical = true), beside, below), five.take(3))

        val copies = listOf(2, 12, 22).map { place(x = 6, y = it, width = 6, height = 10) }
        assertEquals(copies + beside.grid + below.grid.copy(y = 32), places)
    }

    @Test
    fun `a number of copies that does not divide the grid leaves no gap`() {
        val places = place(rowOf(source.with(perRow = 6)), five)

        assertEquals(places.drop(1).map { it.x }, places.dropLast(1).map { it.x + it.width })
        assertEquals(24, places.last().run { x + width })
    }

    @Test
    fun `two repeated panels move the panels below by both heights`() {
        val second = panel("3", repeat = "server", grid = place(x = 0, y = 12, width = 24, height = 5))

        val places = place(rowOf(source.with(isVertical = true), second.with(isVertical = true)), five.take(2))

        assertEquals(listOf(2, 12, 22, 27), places.map { it.y })
    }

    /** The grid of Grafana moves a panel down when another one is in its place. */
    @Test
    fun `copies move the panels that were next to their panel`() {
        val beside = panel("3", repeat = "server", grid = place(x = 12, y = 2, width = 12, height = 10))
        val last = panel("4", grid = place(x = 18, y = 2, width = 6, height = 4))

        val places = place(rowOf(source, beside, last, below), five.take(2))

        val expected = listOf(0 to 2, 12 to 2, 0 to 12, 12 to 12, 18 to 22, 0 to 22)
        assertEquals(expected, places.map { it.x to it.y })
    }

    @Test
    fun `an empty variable has the word None`() {
        assertEquals(listOf("On None"), titlesWithout(hasAll = false))
        assertEquals(listOf("On All"), titlesWithout(hasAll = true))
    }

    @Test
    fun `an empty variable also gives one row`() {
        val row = rowOf(panel("1"), title = "Row \$server", repeat = "server")

        assertEquals(listOf("Row None"), resolve(row, emptyList(), hasAll = false).map { it.title })
    }

    private fun titlesWithout(hasAll: Boolean): List<String> =
        resolve(rowOf(source.copy(title = "On \$server")), emptyList(), hasAll).flatMap { it.panels }.map { it.title }

    private fun place(
        row: Row,
        options: List<VariableOption>,
    ): List<GridPosition> = resolve(row, options, hasAll = true).flatMap { it.panels }.map { it.grid }

    private fun resolve(
        row: Row,
        options: List<VariableOption>,
        hasAll: Boolean,
    ): List<Row> {
        val choice = Variable.Choice(isMulti = true, hasAll = hasAll, allValue = null)
        var rows = emptyList<Row>()
        runTest {
            val variables = listOf(customVariable("server", options, choice))
            val selection = selecting("server" to VariableValue.All)
            rows = EngineBench(this).resolve(dashboard(row, variables = variables), selection).rows
        }
        return rows
    }

    private fun Panel.with(
        isVertical: Boolean = false,
        perRow: Int = 4,
    ) = copy(repeatLayout = RepeatLayout(isVertical, perRow))

    private fun place(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
    ) = GridPosition(x = x, y = y, width = width, height = height)
}
