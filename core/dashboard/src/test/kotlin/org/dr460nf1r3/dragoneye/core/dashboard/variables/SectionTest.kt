package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SectionTest {
    private val job = jobVariable()
    private val host = queryVariable("host", query = "hosts of \$job")

    @Test
    fun `a row and the tabs in it repeat together, and each copy finds its parent`() =
        runTest {
            val outer = section("row", repeat = "job", title = "Row \$job")
            val tab = section("tab", panel("1"), title = "Tab \$job").copy(parent = SectionKey("row"), isTab = true)

            val resolved = EngineBench(this).resolve(dashboard(outer, tab, variables = listOf(job)))

            assertEquals(listOf("Row app", "Tab app", "Row node", "Tab node"), resolved.rows.map { it.title })
            assertEquals(listOf(null, "row/job=app", null, "row/job=node"), resolved.rows.map { it.parent?.value })
            assertEquals(
                4,
                resolved.rows
                    .map { it.key }
                    .toSet()
                    .size,
            )
        }

    @Test
    fun `each copy of a row has its own options and its own value`() =
        runTest {
            val bench = benchWithHosts()
            val row = section("row", panel("1", expression = "\$host"), repeat = "job").copy(variables = listOf(host))
            val node = SectionKey("row/job=node")
            val selection = VariableSelection(sections = mapOf(node to mapOf("host" to chosen("node-2"))))

            val resolved = bench.resolve(dashboard(row, variables = listOf(job)), selection)

            assertEquals(listOf("hosts of app", "hosts of node"), bench.source.queries.sorted())
            assertEquals(chosen("app-1"), resolved.valueAt("row/job=app"))
            assertEquals(chosen("node-2"), resolved.valueAt("row/job=node"))
            assertEquals(listOf("host"), resolved.variablesOf(resolved.rows.last()).map { it.variable.name })
        }

    @Test
    fun `a panel uses the variable of its row and not the one of the dashboard with the same name`() =
        runTest {
            val bench = benchWithHosts()
            val inner = section("in", panel("2", expression = "\$job \$host")).copy(parent = SectionKey("out"))
            val row = section("out").copy(variables = listOf(customVariable("job", optionsOf("db")), host))
            val dashboard = dashboard(rowOf(panel("1", expression = "\$job")), row, inner, variables = listOf(job))

            val resolved = bench.resolve(dashboard, selecting("job" to chosen("node")))
            bench.viewer.panels(viewOf(resolved, "1", "2")).collect {}

            assertEquals(listOf("node", "db db-1"), bench.panels.requests.map { it.targets.single().expression })
            assertEquals(listOf(null, SectionKey("out")), resolved.rows.flatMap { it.panels }.map { it.section })
        }

    /** A row hides the variable of the dashboard with the same name, also for the length of its interval. */
    @Test
    fun `the automatic interval of a row or a tab has a length in its panels and queries`() =
        runTest {
            val host = queryVariable("host", query = "\$step \$__auto_interval_step")
            val row =
                section("row", panel("1", expression = "rate(x[\$step]) \$__auto_interval_step"))
                    .copy(variables = listOf(automatic(steps = 60), host))

            listOf(row, row.copy(isTab = true)).forEach { section ->
                val bench = EngineBench(this)

                val resolved = bench.resolve(dashboard(section, variables = listOf(automatic(steps = 6))))
                bench.viewer.panels(viewOf(resolved, "1")).collect {}

                assertEquals(listOf("1m 1m"), bench.source.queries)
                assertEquals(listOf("rate(x[1m]) 1m"), bench.panels.requests.map { it.targets.single().expression })
            }
        }

    @Test
    fun `another value in one copy loads nothing in the other copies`() =
        runTest {
            val bench = benchWithHosts()
            val zone = queryVariable("zone", query = "zones of \$host")
            val row = section("row", repeat = "job").copy(variables = listOf(host, zone))
            val dashboard = dashboard(row, variables = listOf(job))
            val before = bench.resolve(dashboard)
            bench.source.requests.clear()
            val selection =
                VariableSelection(sections = mapOf(SectionKey("row/job=app") to mapOf("host" to chosen("app-2"))))

            bench.resolve(
                dashboard,
                selection,
                earlier = EarlierResolution(before, VariableSelection(), LAST_HOUR),
            )

            assertEquals(listOf("zones of app-2"), bench.source.queries)
        }

    @Test
    fun `a section without variables adds none`() =
        runTest {
            val resolved = EngineBench(this).resolve(dashboard(section("row", panel("1")), variables = listOf(job)))

            assertEquals(emptyMap<SectionKey, List<ResolvedVariable>>(), resolved.sections)
            assertNull(
                resolved.rows
                    .single()
                    .panels
                    .single()
                    .section,
            )
        }

    private fun section(
        key: String,
        vararg panels: Panel,
        title: String? = null,
        repeat: String? = null,
    ): Row = rowOf(*panels, title = title, repeat = repeat).copy(key = SectionKey(key))

    private fun TestScope.benchWithHosts() =
        EngineBench(this).apply {
            source.answer = { query ->
                val name = query.substringAfterLast(' ')
                Outcome.Success(listOf("$name-1", "$name-2"))
            }
        }

    private fun ResolvedDashboard.valueAt(section: String) =
        sections.getValue(SectionKey(section)).single { it.variable.name == "host" }.value

    private fun automatic(steps: Int): Variable =
        Variable.Interval(
            name = "step",
            label = null,
            isHidden = false,
            saved = chosen("\$__auto"),
            options = emptyList(),
            automatic = Variable.Interval.Automatic(steps = steps, minimum = "10s"),
        )
}
