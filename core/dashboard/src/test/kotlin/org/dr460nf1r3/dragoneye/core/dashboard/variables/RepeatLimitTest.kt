package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A query can give any number of values, and each copy needs memory. */
class RepeatLimitTest {
    private val panel = panel("p").copy(repeat = "b")

    @Test
    fun `a panel and a row have 1000 copies, and the dashboard says that some are missing`() =
        runTest {
            val panels = EngineBench(this).resolve(rowOf(panel), b = 1_001)
            assertEquals(listOf(1_000), panels.rows.map { it.panels.size })
            val last =
                panels.rows
                    .last()
                    .panels
                    .last()
            assertEquals("p/b=1000", last.key.value)
            assertEquals(true, panels.hasTooManyCopies)

            val rows = EngineBench(this).resolve(rowOf(panel("p"), repeat = "a"), a = 1_001)
            assertEquals(1_000 to true, rows.rows.size to rows.hasTooManyCopies)

            assertEquals(false, EngineBench(this).resolve(rowOf(panel), b = 1_000).hasTooManyCopies)
        }

    @Test
    fun `the copies of a row and the ones in it share the limit`() =
        runTest {
            val fitting = EngineBench(this).resolve(rowOf(panel, repeat = "a"), a = 100, b = 9)
            assertEquals(900 to false, fitting.rows.sumOf { it.panels.size } to fitting.hasTooManyCopies)

            val many = EngineBench(this).resolve(rowOf(panel, repeat = "a"), a = 100, b = 10)
            assertEquals(900 to true, many.rows.sumOf { it.panels.size } to many.hasTooManyCopies)
        }

    @Test
    fun `all rows and panels of a dashboard share the limit`() =
        runTest {
            val panels = List(100) { panel("p$it").copy(repeat = "b") }
            val beside = EngineBench(this).resolve(rowOf(*panels.toTypedArray()), b = 1_000)
            assertEquals(1_000 to true, beside.rows.sumOf { it.panels.size } to beside.hasTooManyCopies)

            val rows = List(100) { rowOf(panel, repeat = "a").copy(key = SectionKey("$it")) }
            val nested = EngineBench(this).resolve(*rows.toTypedArray(), a = 5, b = 1_000)
            assertEquals(500 to 500, nested.rows.size to nested.rows.sumOf { it.panels.size })
            assertEquals(true, nested.hasTooManyCopies)
        }

    /** The time of the search would grow with the square of the panels. */
    @Test
    fun `the search for free places looks at each panel only a few times`() {
        val copies = List(1_000) { GridPosition(x = it % 4 * 6, y = it / 4 * 5, width = 6, height = 5) }
        val source = panel.copy(grid = copies.first())
        val others =
            List(4_000) { index ->
                panel("o$index", grid = GridPosition(x = index % 2 * 12, y = index / 8, width = 12, height = 3))
            }
        val columns = GridColumns()

        val offsets = offsetsOf(others.associateWith { listOf(it.grid) } + (source to copies), columns)

        assertEquals(5_001, offsets.size + 1_000)
        assertTrue("${columns.looks} looks", columns.looks < 100 * 5_000)
    }

    private suspend fun EngineBench.resolve(
        vararg rows: Row,
        a: Int = 1,
        b: Int = 1,
    ): ResolvedDashboard {
        val variables =
            mapOf("a" to a, "b" to b).map { (name, count) ->
                val options = optionsOf(*Array(count) { "${it + 1}" })
                customVariable(name = name, options = options, choice = MULTI_WITH_ALL, saved = VariableValue.All)
            }
        return resolve(dashboard(*rows, variables = variables))
    }
}
