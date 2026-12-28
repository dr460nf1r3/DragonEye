package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.isVisibleWith
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The variables of the dashboards of the test stack, as a Viewer sees them. */
class DashboardVariablesStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `each type of variable gives its value to a text`() =
        runTest {
            val texts = app.openWithToken(profile, "dragoneye-variables").texts().toMap()

            assertEquals(TEXTS, texts - "Time")
            assertTrue(texts.getValue("Time").matches(Regex("""20\d\d \S+""")))
        }

    @Test
    fun `an odd value does not break out of a query`() =
        runTest {
            val states = app.statesByTitle(profile, app.openWithToken(profile, "dragoneye-variables"))

            val state = states.getValue("Odd values in a query") as PanelState.Ready
            assertEquals(emptyMap<String, String>(), state.data.errors)
        }

    @Test
    fun `repeats the rows and the panels`() =
        runTest {
            val rows = app.openWithToken(profile, "dragoneye-repeats").rows

            val places = rows.associate { row -> row.title to row.panels.map { it.title to (it.grid.x to it.grid.y) } }
            assertEquals(REPEATS, places)
        }

    @Test
    fun `a section has its own variables`() =
        runTest {
            val resolved = app.openWithToken(profile, "dragoneye-sections")

            assertEquals(SECTIONS, resolved.rows.map { row -> row.title to row.panels.map { it.title } })
            assertEquals(resolved.rows.map { it.parent == null }, resolved.rows.map { it.isTab })
            assertEquals(SECTION_TEXTS, resolved.texts().toMap())
        }

    @Test
    fun `another value and a longer time change what is visible`() =
        runTest {
            val test = VariableSelection(mapOf("env" to valueOf("test")))
            val other = app.openWithToken(profile, "dragoneye-sections", selection = test)
            val long = app.openWithToken(profile, "dragoneye-sections", TimeWindow(from = "now-2d", to = "now"))

            val conditions = listOf("Shown for a day", "Hidden for prod", "Without data", "With data")
            assertEquals(conditions, other.panelsIn("Conditions"))
            assertEquals(listOf("Shown for prod"), other.panelsIn("Only test"))
            assertFalse("Shown for a day" in long.panelsIn("Conditions"))
        }

    @Test
    fun `the answer of Prometheus hides a panel without data`() =
        runTest {
            val resolved = app.openWithToken(profile, "dragoneye-sections")
            val states = app.statesByTitle(profile, resolved)

            val hidden = resolved.panels().filterNot { it.isVisibleWith(states[it.title]) }
            assertEquals(listOf("Without data"), hidden.map { it.title })
        }

    @Test
    fun `a dashboard has the shared variables of the organization and of its folder`() =
        runTest {
            val resolved = app.openWithToken(profile, "dragoneye-shared")

            assertEquals(listOf("Values" to "organization folder own"), resolved.texts())
            assertEquals(listOf("shared_global", "shared_folder", "own"), resolved.variables.map { it.variable.name })
        }

    private fun ResolvedDashboard.panelsIn(title: String) =
        rows.flatMap { row -> if (row.title == title) row.panels.map { it.title } else emptyList() }

    private companion object {
        /** What Grafana 13.4 puts into the same texts. */
        val TEXTS =
            mapOf(
                "Data source" to "prometheus",
                "Data sources" to "prometheus,prometheus-b",
                "Job" to "node,prometheus is node, prometheus",
                "Instance" to """(127\.0\.0\.1:9090|127\.0\.0\.1:9100)""",
                "Metric" to "up",
                "Cycle" to "alertmanager, grafana",
                "Label names" to "__name__",
                "Label names of a metric" to "domainname",
                "Label values" to "alertmanager",
                "Metrics" to "node_memory_MemAvailable_bytes",
                "Query result" to "alertmanager",
                "Series" to "up{instance=&quot;127.0.0.1:9100&quot;,job=&quot;node&quot;}",
                "Several data sources" to "alertmanager",
                "Expression on the text" to "node",
                "Static options" to "alertmanager",
                "All with a reference" to "no.*",
                "Search" to "alertmanager",
                "Failed" to "kept",
                "Custom" to "2 Two",
                "Fields" to "blue@dragoneye.test,red@dragoneye.test 3,4 b",
                "Odd values" to """["quo\"te","brace}"]""",
                "Constant" to "no",
                "Interval" to "2m",
                "Text" to "free text",
                "Switch" to "on",
                "Unknown type" to "saved",
                "Place" to "Variables dragoneye-variables Main Org. 1 sa-1-dragoneye-viewer default",
            )
        val REPEATS =
            mapOf(
                "Job node" to jobPanels("node"),
                "Job prometheus" to jobPanels("prometheus"),
                "Directions" to listOf("Down a" to (0 to 14), "Down b" to (0 to 17), "Down c" to (0 to 20)),
                "Without a value" to
                    listOf("None: None" to (0 to 24), "All: All" to (0 to 27), "Single x" to (0 to 30)),
            )
        val SECTIONS =
            listOf(
                "Overview" to emptyList(),
                "Dashboard values" to listOf("Outer"),
                "Section values" to listOf("Inner", "Up of node", "Up of prometheus"),
                "Outer row" to emptyList(),
                "Row in a row" to listOf("Nested"),
                "Zone east" to listOf("Zone east"),
                "Zone west" to listOf("Zone west"),
                "Conditions" to listOf("Shown for prod", "Shown for a day", "Without data", "With data"),
            )
        val SECTION_TEXTS =
            mapOf(
                "Outer" to "level dashboard env prod",
                "Inner" to "level row env prod",
                "Nested" to "level outer row env inner",
                "Zone east" to "zone east",
                "Zone west" to "zone west",
                "Shown for prod" to "prod",
                "Shown for a day" to "a day",
            )

        private fun jobPanels(job: String) =
            listOf(
                "Part a of $job" to (0 to 1),
                "Part b of $job" to (12 to 1),
                "Part c of $job" to (0 to 4),
                "Up of $job" to (0 to 10),
            )
    }
}
