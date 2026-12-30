package org.dr460nf1r3.dragoneye.core.query.console

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleTest {
    private val viewer = FakeDashboardViewer()
    private val console = Console(viewer)
    private val query = ConsoleQuery("up", ConsoleQuery.Mode.TABLE, TimeWindow(from = "now-6h", to = "now"))

    @Test
    fun `a table is an instant query on the Prometheus of the profile`() {
        val panel = console.panel(SAMPLE_PROFILE, query)

        val target = panel.targets.single()
        assertEquals(true to false, target.isInstant to target.isRange)
        assertEquals("table", target.format)
        assertEquals(SAMPLE_PROFILE.prometheusUid, target.sourceUid)
        assertTrue(panel.content is PanelContent.Table)
    }

    /** The adapter only names the series of a query that has its expression in the model too. */
    @Test
    fun `a graph is a range query with the names of Grafana`() {
        val panel = console.panel(SAMPLE_PROFILE, query.copy(mode = ConsoleQuery.Mode.GRAPH))

        val target = panel.targets.single()
        assertEquals(false to true, target.isInstant to target.isRange)
        assertEquals("__auto", target.legend)
        assertEquals(JsonPrimitive("up"), target.model["expr"])
        assertTrue(panel.content is PanelContent.TimeSeries)
    }

    /** The options tell the adapter that the target is for Loki. */
    @Test
    fun `a LogQL query goes to the Loki of the link or of the profile`() {
        val profile = SAMPLE_PROFILE.copy(lokiUid = "loki")
        val logql = query.copy(language = QueryLanguage.LOGQL)

        val table = console.panel(profile, logql).targets.single()
        val linked = console.panel(profile, logql.copy(source = "other")).targets.single()
        val promql = console.panel(profile, query.copy(source = "other")).targets.single()

        assertEquals("loki" to "table", table.sourceUid to table.format)
        assertNotNull(table.loki)
        assertEquals("other", linked.sourceUid)
        assertEquals(profile.prometheusUid to null, promql.sourceUid to promql.loki)
    }

    /** The navigation keeps the query as text while Android has stopped the app, also during an update. */
    @Test
    fun `the state of an older version is a PromQL query`() {
        val text = """{"expression":"up","mode":"GRAPH","window":{"from":"now-6h","to":"now"}}"""

        assertEquals(query.copy(mode = ConsoleQuery.Mode.GRAPH), Json.decodeFromString<ConsoleQuery>(text))
        assertEquals(text, Json.encodeToString(query.copy(mode = ConsoleQuery.Mode.GRAPH)))
    }

    @Test
    fun `runs the query one time for its period and width`() =
        runTest {
            val states = console.run(SAMPLE_PROFILE, query, width = 720)
            assertEquals(PanelState.Loading, states.first())
            val failed = PanelState.Failed(StackError.SignedOut)

            val view = viewer.views.single()
            viewer.panelStates.value = mapOf(view.widths.keys.single() to failed)

            assertEquals(failed, states.first())
            assertEquals(TimeWindow(from = "now-6h", to = "now") to null, view.window to view.refresh)
            assertEquals(listOf(720), view.widths.values.toList())
            assertEquals(
                "up",
                view.resolved.rows
                    .single()
                    .panels
                    .single()
                    .targets
                    .single()
                    .expression,
            )
        }
}
