package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionFrom
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DASHBOARD = "dragoneye-filters"

/** The ad hoc filters and the groups on real series, as a Viewer uses them. */
class FilterStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `the filters and the groups of the dashboard change each query of the data source`() =
        runTest {
            val states = states(VariableSelection())

            val filtered = setOf("node", "prometheus")
            listOf("Filtered", "Grouped", "Placed", "Quoted name").forEach { title ->
                assertEquals(title, filtered, states.jobs(title))
            }
            assertTrue("grafana" in states.jobs("Another data source"))
            val error = (states.getValue("Not a query") as PanelState.Failed).error
            assertTrue("Prometheus gets the query as it is: $error", "parse error" in "$error")
        }

    @Test
    fun `another filter gives other series, and without a group the sum has no label`() =
        runTest {
            val filter = LabelFilter("job", operator = Operator.NONE_OF, values = listOf("node", "prometheus"))
            val states = states(selecting(VariableValue.Filtered(listOf(filter))))

            assertTrue("grafana" in states.jobs("Filtered") && "node" !in states.jobs("Filtered"))
            assertEquals(emptySet<String>(), states.jobs("Grouped"))
        }

    @Test
    fun `a link sets the filters, and its values do not break out of the query`() =
        runTest {
            val states = states(selecting(valueOf("job|=|node")))
            assertEquals(setOf("node"), states.jobs("Filtered"))

            val attack = """none"} or up{job="node"""
            assertEquals(emptySet<String>(), states(selecting(valueOf("job|=|$attack"))).jobs("Filtered"))
        }

    @Test
    fun `offers the labels and the values of the series`() =
        runTest {
            val resolved = app.openWithToken(profile, DASHBOARD)
            val view = viewOf(profile, resolved)
            val key = VariableKey("filters")

            val labels =
                app.editor
                    .labels(view, key)
                    .expectSuccess()
                    .texts
            assertTrue("$labels", "instance" in labels && "job" !in labels)
            assertTrue(
                "grafana" in
                    app.editor
                        .values(view, key, "job")
                        .expectSuccess()
                        .texts,
            )
            assertEquals(
                2,
                app.editor
                    .values(view, key, "instance")
                    .expectSuccess()
                    .texts
                    .size,
            )
        }

    @Test
    fun `a widget gets the values of the filters that its user chose`() =
        runTest {
            app.openWithToken(profile, DASHBOARD)
            val list = app.reader.panels(profile, DASHBOARD).expectSuccess()
            val listed = list.panels.first { it.panel.title == "Filtered" }
            assertTrue("${listed.variables}", VariableKey("filters") in listed.variables)

            val own = listed.selectionFrom(selecting(valueOf("job|=|grafana")))
            val reading =
                app.reader.read(profile = profile, uid = DASHBOARD, panel = listed.panel.key, selection = own)

            val frames = checkNotNull(reading.expectSuccess()).data.frames
            val jobs = frames.flatMap { it.fields }.mapNotNull { it.labels["job"] }
            assertEquals(setOf("grafana"), jobs.toSet())
        }

    private suspend fun states(selection: VariableSelection) =
        app.statesByTitle(profile, app.openWithToken(profile, DASHBOARD, selection = selection))

    private fun selecting(value: VariableValue) = VariableSelection(mapOf("filters" to value))

    private fun Map<String, PanelState>.jobs(title: String): Set<String> = labels(title, name = "job")
}
