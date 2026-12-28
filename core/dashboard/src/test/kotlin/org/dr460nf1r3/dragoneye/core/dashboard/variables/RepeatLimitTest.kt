package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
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
    fun `the copies of a row share the limit`() =
        runTest {
            val fitting = EngineBench(this).resolve(rowOf(panel, repeat = "a"), a = 100, b = 10)
            assertEquals(1_000 to false, fitting.rows.sumOf { it.panels.size } to fitting.hasTooManyCopies)

            val many = EngineBench(this).resolve(rowOf(panel, repeat = "a"), a = 100, b = 11)
            assertEquals(1_000 to true, many.rows.sumOf { it.panels.size } to many.hasTooManyCopies)
        }

    private suspend fun EngineBench.resolve(
        row: Row,
        a: Int = 1,
        b: Int = 1,
    ): ResolvedDashboard {
        val variables =
            mapOf("a" to a, "b" to b).map { (name, count) ->
                val options = optionsOf(*Array(count) { "${it + 1}" })
                customVariable(name = name, options = options, choice = MULTI_WITH_ALL, saved = VariableValue.All)
            }
        return resolve(dashboard(row, variables = variables))
    }
}
