package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardCalendar
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Address
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink.Target.Tagged
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Month
import kotlin.time.Duration.Companion.seconds

class DashboardParserTest {
    private val parser = DashboardParser(Fixtures.names, hasLoki = true)

    @Test
    fun `reads the settings of the dashboard`() {
        val node = parser.parse(recorded("dashboard-node"), isStarred = true).value()
        val panels = parser.parse(recorded("dashboard-panels"), isStarred = false).value()

        assertEquals("dragoneye-node" to "Node overview", node.uid to node.title)
        assertEquals(TimeWindow(from = "now-15m", to = "now"), node.window)
        assertEquals(10.seconds, node.refresh)
        assertEquals(DashboardZone.Device, node.timeZone)
        assertTrue(node.isStarred)
        assertNull(panels.refresh)
        assertEquals(DashboardZone.Fixed("UTC"), panels.timeZone)
        assertEquals(listOf("source", "job", "instance", "step", "env", "note"), panels.variables.map { it.name })
    }

    @Test
    fun `reads the fiscal year and the start of the week`() {
        val expected =
            mapOf(
                """"fiscalYearStartMonth": 3, "weekStart": "saturday"""" to
                    DashboardCalendar(Month.APRIL, DayOfWeek.SATURDAY),
                """"fiscalYearStartMonth": 12, "weekStart": "browser"""" to DashboardCalendar(),
                """"weekStart": """"" to DashboardCalendar(),
            )

        assertEquals(
            expected,
            expected.mapValues { (options, _) ->
                parser
                    .parse("""{"dashboard": {"uid": "a", "title": "A", $options}}""", isStarred = false)
                    .value()
                    .calendar
            },
        )
    }

    @Test
    fun `reads how a panel repeats and its own time zone`() {
        val panels =
            parse(
                """
                {"id": 1, "repeat": "job", "repeatDirection": "v"},
                {"id": 2, "repeat": "job", "repeatDirection": "h", "maxPerRow": 6, "options": {"timezone": ["utc"]}},
                {"id": 3, "maxPerRow": 0, "options": {"timezone": ["browser"]}}, {"id": 4, "options": {"timezone": [""]}}
                """.trimIndent(),
            ).rows.single().panels

        val layouts =
            listOf(RepeatLayout(isVertical = true), RepeatLayout(perRow = 6), RepeatLayout(), RepeatLayout())
        assertEquals(layouts, panels.map { it.repeatLayout })
        val zones = listOf(null, DashboardZone.Fixed("UTC"), DashboardZone.Device, null)
        assertEquals(zones, panels.map { it.timeZone })
    }

    @Test
    fun `reads the links of both schemas`() {
        val classic = parser.parse(recorded("dashboard-panels"), isStarred = false).value()
        val converted = parser.parse(recorded("dashboard-v2"), isStarred = false).value()

        val nodes =
            DashboardLink(title = "Nodes", target = Address("/d/dragoneye-node"), hasTime = true, hasVariables = true)
        val tagged = Tagged(listOf("dragoneye", "test"))
        val tests = DashboardLink(title = "Test dashboards", target = tagged, hasTime = true, hasVariables = false)
        assertEquals(listOf(nodes, tests), classic.links)
        val address = Address("https://prometheus.io/docs/prometheus/latest/querying/basics/")
        val docs =
            DashboardLink(
                title = "Prometheus query of \${job}",
                target = address,
                hasTime = false,
                hasVariables = false,
            )
        assertEquals(listOf(docs), converted.links)
    }

    @Test
    fun `reads the links of the newer API and skips an unfinished one`() {
        val links = """{"type": "link", "title": "Empty"}, {"type": "dashboards"}, {"url": "/d/a"}, "text""""
        val answer = """{"metadata": {"name": "a"}, "spec": {"title": "A", "links": [$links]}}"""

        val targets =
            parser
                .parse(answer, isStarred = false)
                .value()
                .links
                .map { it.target }

        assertEquals(listOf(Tagged(emptyList()), Address("/d/a")), targets)
    }

    @Test
    fun `puts each panel into the row above it`() {
        val node = parser.parse(recorded("dashboard-node"), isStarred = false).value()
        val panels = parser.parse(recorded("dashboard-panels"), isStarred = false).value()

        assertEquals(listOf<String?>(null), node.rows.map { it.title })
        val expected =
            mapOf(
                "Graphs" to listOf("2", "3"),
                "Values" to listOf("5", "6", "7", "8"),
                "Faults" to listOf("10", "11", "12", "13"),
                "Collapsed" to listOf("15"),
            )
        assertEquals(expected, panels.rows.associate { row -> row.title to row.panels.map { it.key.value } })
        assertEquals(listOf("Collapsed"), panels.rows.filter { it.isCollapsed }.map { it.title })
    }

    @Test
    fun `does not hide a panel that is below a collapsed row`() {
        val rows =
            parse(
                """
                {"type": "row", "title": "Details", "collapsed": true, "repeat": "job", "gridPos": {"y": 1}},
                                {"id": 2, "title": "Below", "gridPos": {"y": 2, "x": 12}},
                                {"id": 3, "title": "Left", "gridPos": {"y": 2, "x": 0}},
                                {"id": 1, "title": "First", "gridPos": {"y": 0}}
                """.trimIndent(),
            ).rows

        assertEquals(listOf(null, "Details", null), rows.map { it.title })
        assertEquals(listOf(null, "job", null), rows.map { it.repeat })
        assertEquals(listOf(listOf("First"), emptyList(), listOf("Left", "Below")), rows.titles())
    }

    @Test
    fun `gives each panel its own key`() {
        val keys =
            parse("""{"id": 1}, {"id": 1}, {"id": 1}, {}, {}""")
                .rows
                .single()
                .panels
                .map { it.key }

        assertEquals(5, keys.toSet().size)
    }

    @Test
    fun `reads a dashboard that Grafana stored in schema v2`() {
        val dashboard = parser.parse(recorded("dashboard-v2"), isStarred = false).value()

        val panel =
            dashboard.rows
                .single()
                .panels
                .single()
        assertEquals("Targets up", panel.title)
        assertEquals("prometheus", panel.targets.single().sourceUid)
        assertTrue(panel.content is PanelContent.Stat)
        assertTrue(dashboard.variables.single() is Variable.Custom)
    }

    @Test
    fun `reads a dashboard from before the data sources had IDs`() {
        val dashboard = parser.parse(recorded("dashboard-legacy"), isStarred = false).value()

        val panels = dashboard.rows.single().panels
        val sources = panels.flatMap { it.targets }.map { it.sourceUid }.toSet()
        assertEquals(setOf("prometheus", "__expr__"), sources)
        assertTrue(PanelContent.Unsupported("graph", Reason.EXTERNAL_PLUGIN) in panels.map { it.content })
        assertTrue(PanelContent.Unsupported("Lib", Reason.NO_LIBRARY_PANEL) in panels.map { it.content })
        assertNull(dashboard.refresh)
    }

    @Test
    fun `uses the defaults of Grafana for a dashboard that is almost empty`() {
        val dashboard =
            parser
                .parse("""{"dashboard": {"uid": "a", "title": "A", "timezone": "Mars/Base"}}""", isStarred = false)
                .value()

        assertEquals(TimeWindow(from = "now-6h", to = "now"), dashboard.window)
        assertEquals(DashboardZone.Device, dashboard.timeZone)
        assertTrue(dashboard.rows.isEmpty())
    }

    @Test
    fun `names the reason why an answer is not a dashboard`() {
        val answers =
            mapOf(
                "<html>" to "JSON",
                "[]" to "JSON",
                "{}" to "dashboard",
                """{"dashboard": {"title": "A"}}""" to "uid",
                """{"dashboard": {"uid": "a"}}""" to "title",
                """{"dashboard": {"uid": "a", "title": "A", "schemaVersion": 14, "rows": [{}]}}""" to "14",
            )

        answers.forEach { (answer, reason) ->
            val error = (parser.parse(answer, isStarred = false) as Outcome.Failure).error as StackError.Malformed
            assertTrue("$answer gave ${error.detail}", reason in error.detail)
        }
    }

    private fun parse(panels: String): Dashboard {
        val answer = """{"dashboard": {"uid": "a", "title": "A", "panels": [$panels]}}"""
        return parser.parse(answer, isStarred = false).value()
    }

    private fun List<Row>.titles() = map { row -> row.panels.map { it.title } }
}
