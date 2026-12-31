package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.dataOf
import org.dr460nf1r3.dragoneye.core.assistant.panel
import org.dr460nf1r3.dragoneye.core.assistant.series
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

private val RANGE = TimeRange(start = NOW - HOUR, end = NOW)

class DashboardToolsTest {
    private val cpu = panel("cpu", expression = "rate(cpu[5m])")

    @Test
    fun `finds a dashboard, and then its panels with their variables`() =
        runTest {
            val bench = benchWithPanels()
            bench.catalog.summaries +=
                DashboardSummary(
                    uid = "nodes",
                    title = "Nodes",
                    folder = "Linux",
                    tags = listOf("os"),
                    isStarred = true,
                )
            bench.panels.refused[PanelKey("lines")] = ListedPanel.Refusal.CONFIDENTIAL

            val found = bench.read(ToolName.FIND_DASHBOARDS, """{"search": "nod"}""").content
            val panels = bench.read(ToolName.FIND_DASHBOARDS, """{"uid": "nodes"}""").content

            assertTrue(found, "- uid=nodes Nodes folder=Linux tags=[os] starred" in found)
            assertTrue(panels, "Variable job: node, web" in panels)
            assertTrue(panels, "- key=cpu CPU queries: rate(cpu[5m])" in panels)
            assertTrue(panels, "- key=lines Lines (read_panel cannot read it" in panels)
        }

    /** The model needs the form that the type of the data source has. */
    @Test
    fun `a query that has no expression is shown as Grafana stores it`() =
        runTest {
            val bench = benchWithPanels()
            val model = JsonObject(mapOf("rawSql" to JsonPrimitive("SELECT 1"), "refId" to JsonPrimitive("A")))
            val targets = cpu.targets.map { it.copy(expression = "", sourceUid = "shop", model = model) }
            bench.panels.dashboards["nodes"] =
                listOf(readingOf(cpu.copy(targets = targets), dataOf()))

            val panels = bench.read(ToolName.FIND_DASHBOARDS, """{"uid": "nodes"}""").content

            assertTrue(panels, """queries: source=shop {"rawSql":"SELECT 1","refId":"A"}""" in panels)
        }

    @Test
    fun `reads a panel in its zone with the chosen values and period`() =
        runTest {
            val bench = benchWithPanels()
            val input =
                """{"dashboard": "nodes", "panel": "cpu", "variables": {"job": ["web"]}, "from": "now-6h"}"""

            val content = bench.read(ToolName.READ_PANEL, input).content

            assertTrue(content, "The times are in the zone Z." in content)
            assertTrue(content, "from 2026-12-31T11:59:00Z one value each 60s: 1 2" in content)
            val chosen = VariableSelection(mapOf("job" to VariableValue.Chosen(listOf(option("web")))))
            assertEquals(chosen, bench.panels.selections.last())
            assertEquals(setOf(TimeWindow(from = "now-6h", to = "now")), bench.panels.windows.toSet())
        }

    /** The value goes into the text of a query, so it must not be able to change this query. */
    @Test
    fun `accepts only a value that the variable offers`() =
        runTest {
            val bench = benchWithPanels()

            fun input(variables: String) = """{"dashboard": "nodes", "panel": "cpu", "variables": $variables}"""
            val foreign = bench.read(ToolName.READ_PANEL, input("""{"job": ["node\"} or up{job=\"a"]}"""))
            val several = bench.read(ToolName.READ_PANEL, input("""{"job": ["node", "web"]}"""))
            val unknown = bench.read(ToolName.READ_PANEL, input("""{"host": ["a"]}"""))

            assertTrue(
                foreign.content,
                "does not offer" in foreign.content && "It offers: node, web" in foreign.content,
            )
            assertTrue(several.content, "needs one value" in several.content)
            assertTrue(unknown.content, "no variable `host`" in unknown.content)
            assertTrue(listOf(foreign, several, unknown).all { it.isError })
            assertEquals(setOf(VariableSelection()), bench.panels.selections.toSet())
        }

    @Test
    fun `a panel with log lines and a missing panel are errors with a way to go on`() =
        runTest {
            val bench = benchWithPanels()
            bench.panels.refused[PanelKey("lines")] = ListedPanel.Refusal.CONFIDENTIAL

            val lines = bench.read(ToolName.READ_PANEL, """{"dashboard": "nodes", "panel": "lines"}""")
            val missing = bench.read(ToolName.READ_PANEL, """{"dashboard": "nodes", "panel": "none"}""")

            assertTrue(lines.isError && "Use query_logs" in lines.content)
            assertFalse("min=" in lines.content)
            assertTrue(missing.isError && "There is no such panel." in missing.content)
        }

    private fun readingOf(
        panel: Panel,
        data: PanelData,
    ) = PanelReading(panel = panel, data = data, zone = ZoneOffset.UTC, range = RANGE)

    private fun TestScope.benchWithPanels() =
        AssistantBench(this).also { bench ->
            val lines = panel("lines", title = "Lines")
            val job = customVariable("job", options = listOf("node", "web"))
            val shown = dashboard(cpu, lines).copy(variables = listOf(job.variable))
            bench.panels.dashboards["nodes"] =
                listOf(cpu, lines).map { readingOf(it, dataOf(series(listOf(1.0, 2.0)))) }
            bench.panels.variables[cpu.key] = setOf(VariableKey("job"))
            bench.panels.resolution = { ResolvedDashboard(shown, listOf(job), shown.rows) }
        }
}
