package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterRequestTest {
    private val filters =
        Variable.Filters(
            name = "filters",
            label = null,
            isHidden = false,
            saved = null,
            sourceUid = "prom",
            base = listOf(LabelFilter("env", Operator.EQUAL, listOf("test"))),
            hasGroups = true,
        )
    private val value =
        VariableValue.Filtered(
            filters =
                listOf(
                    LabelFilter("job", Operator.ONE_OF, listOf("a", "b")),
                    LabelFilter("", Operator.EQUAL, emptyList()),
                ),
            groups = listOf("zone"),
        )

    @Test
    fun `each query of the data source gets the complete filters and the groups`() =
        runTest {
            val targets = sent(benchWith(target("up"), target("down").copy(sourceUid = "other")))

            assertEquals(listOf("up[env=test,job=|a|b]", "down"), targets.map { it.expression })
            assertEquals(listOf(listOf("zone"), emptyList()), targets.map { it.groups })
        }

    @Test
    fun `a query that names the variable has the filters one time`() =
        runTest {
            assertEquals(listOf("up{job=|a|b}"), sent(benchWith(target("up{\$filters}"))).map { it.expression })
        }

    /** The first two are the forms that Grafana has for "All". */
    @Test
    fun `a filter that limits nothing is in no query`() =
        runTest {
            val texts = listOf("env|=__gfp__|\$__all", "env|=~|.*", "job|=~|a.*")
            val row = rowOf(panel("1").copy(targets = listOf(target("up"), target("up{\$filters}").copy(refId = "B"))))
            val bench = EngineBench(this)
            val resolved =
                bench
                    .resolve(
                        dashboard(row, variables = listOf(filters)),
                        selecting("filters" to chosen(*texts.toTypedArray())),
                    )

            bench.viewer.panels(viewOf(resolved, "1")).last()

            assertEquals(
                listOf("up[env=test,job=~a.*]", "up{job=~a.*}"),
                bench.panels.requests
                    .single()
                    .targets
                    .map { it.expression },
            )
            assertEquals(3, (resolved.variables.single().value as VariableValue.Filtered).filters.size)
        }

    @Test
    fun `the text of the filters leaves out one that the data source cannot have, and the panel says so`() =
        runTest {
            val row =
                rowOf(
                    panel("1").copy(targets = listOf(target("up{\$filters}"), target("up").copy(sourceUid = "other"))),
                )
            val bench = EngineBench(this)
            val link = selecting("filters" to chosen("broken|>|1 or x", "job|=|a"))
            val resolved = bench.resolve(dashboard(row, variables = listOf(filters)), link)

            val state =
                bench.viewer
                    .panels(viewOf(resolved, "1"))
                    .last()
                    .getValue(PanelKey("1")) as PanelState.Ready

            assertEquals(
                listOf("up{job=a}", "up"),
                bench.panels.requests
                    .single()
                    .targets
                    .map { it.expression },
            )
            assertEquals(listOf("A"), state.unfiltered)
        }

    @Test
    fun `a panel names the query that the app cannot filter`() =
        runTest {
            val bench = benchWith(target("broken"), target("up").copy(refId = "B"))

            val state = bench.states().getValue(PanelKey("1")) as PanelState.Ready

            assertEquals(listOf("A"), state.unfiltered)
            assertEquals(
                "broken",
                bench.bench.panels.requests
                    .single()
                    .targets
                    .first()
                    .expression,
            )
        }

    @Test
    fun `the console gets the query with the filters`() =
        runTest {
            val opened = benchWith(target("up"))

            val view = viewOf(opened.resolved(), "1")
            val prometheus = view.copy(profile = view.profile.copy(prometheusUid = "prom"))

            assertEquals(
                listOf("up[env=test,job=|a|b]"),
                opened.bench.viewer
                    .expressions(prometheus, PanelKey("1"))
                    .map { it.expression },
            )
        }

    /** A link only has texts, because the address does not tell the type of the variable. */
    @Test
    fun `the filters of a link become filters`() =
        runTest {
            val bench = EngineBench(this)
            val dashboard = dashboard(rowOf(panel("1", expression = "up")), variables = listOf(filters))

            val resolved = bench.resolve(dashboard, selecting("filters" to chosen("job|=|a")))

            assertEquals(
                VariableValue.Filtered(listOf(LabelFilter("job", Operator.EQUAL, listOf("a")))),
                resolved.variables.single().value,
            )
        }

    private suspend fun sent(opened: Opened): List<Target> =
        opened.run {
            states()
            bench.panels.requests
                .single()
                .targets
        }

    private fun TestScope.benchWith(vararg targets: Target) = Opened(EngineBench(this), targets.toList())

    private inner class Opened(
        val bench: EngineBench,
        private val targets: List<Target>,
    ) {
        suspend fun resolved() =
            bench.resolve(
                dashboard(rowOf(panel("1").copy(targets = targets)), variables = listOf(filters)),
                selecting("filters" to value),
            )

        suspend fun states() = bench.viewer.panels(viewOf(resolved(), "1")).last()
    }
}
