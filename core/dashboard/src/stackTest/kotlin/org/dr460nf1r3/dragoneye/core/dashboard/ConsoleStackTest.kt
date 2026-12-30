package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WIDTH = 1_000

/** The console has no query client of its own, so this proves that its one panel is right for the dashboard engine. */
class ConsoleStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a table has a row for each series at the end of the period`() =
        runTest {
            val data = resultOf(ConsoleQuery("""up{job=~"node|missing"}"""))

            val frame = data.frames.single()
            val values = frame.fields.map { it.column }.filterIsInstance<Column.Numbers>()
            assertEquals(
                listOf(0.0, 1.0),
                values
                    .last()
                    .values
                    .toList()
                    .sortedBy { it },
            )
            assertTrue("${frame.fields.map { it.name }}", frame.fields.any { it.name == "job" })
        }

    @Test
    fun `a graph has the samples of the period`() =
        runTest {
            val expression = "rate(node_cpu_seconds_total[\$__rate_interval])"
            val data = resultOf(ConsoleQuery(expression, ConsoleQuery.Mode.GRAPH))

            assertTrue("${data.errors}", data.errors.isEmpty())
            assertTrue(data.frames.size > 1)
        }

    @Test
    fun `a wrong query gives the message of Prometheus`() =
        runTest {
            val state = stateOf(ConsoleQuery("sum("))

            assertTrue("$state", "parse error" in "$state")
        }

    /** `$__auto` is the whole period in an instant query, so the table counts each of the known lines. */
    @Test
    fun `a LogQL table has a row for each series, with the lines of the whole period`() =
        runTest {
            val table = resultOf(LINES_BY_JOB).frames.single()

            assertEquals(listOf("Time", "job", "Value"), table.fields.map { it.name })
            val jobs = (table.fields[1].column as Column.Texts).values
            val counts = (table.fields[2].column as Column.Numbers).values.toList()
            assertEquals(mapOf<String?, Double?>("node" to 5.0, "missing" to 4.0), jobs.zip(counts).toMap())
        }

    @Test
    fun `the lines of a LogQL graph have the names of the labels`() =
        runTest {
            val series = resultOf(LINES_BY_JOB.copy(mode = ConsoleQuery.Mode.GRAPH)).frames.map { it.fields.last() }

            assertEquals(setOf("missing", "node"), series.map { it.displayName }.toSet())
        }

    @Test
    fun `a wrong LogQL query gives the message of Loki`() =
        runTest {
            val state = stateOf(ConsoleQuery("sum(rate({job=", language = QueryLanguage.LOGQL))

            assertTrue("$state", "parse error" in "$state")
        }

    @Test
    fun `the console runs the LogQL query of a panel`() =
        runTest {
            val resolved = app.openWithToken(profile, "dragoneye-logs")
            val panel = resolved.rows.flatMap { it.panels }.single { it.title == "Lines for each job" }
            val view =
                DashboardView(
                    profile = profile,
                    resolved = resolved,
                    window = resolved.dashboard.window,
                    refresh = null,
                    widths = emptyMap(),
                )

            val query = app.viewer.expressions(view, panel.key).single()

            assertEquals("loki", query.lokiSource)
            val linked =
                ConsoleQuery(
                    expression = query.expression,
                    mode = ConsoleQuery.Mode.GRAPH,
                    window = query.window,
                    language = QueryLanguage.LOGQL,
                    source = query.lokiSource,
                )
            assertTrue(resultOf(linked).frames.isNotEmpty())
        }

    private suspend fun resultOf(query: ConsoleQuery): PanelData {
        val state = stateOf(query)
        assertTrue("$state", state is PanelState.Ready)
        return (state as PanelState.Ready).data
    }

    private suspend fun stateOf(query: ConsoleQuery): PanelState {
        assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))
        return Console(app.viewer).run(profile, query, WIDTH).last()
    }

    private companion object {
        val LINES_BY_JOB =
            ConsoleQuery(
                expression = "sum by (job) (count_over_time({job=~\"node|missing\"}[\$__auto]))",
                window = TimeWindow(from = "now-7d", to = "now"),
                language = QueryLanguage.LOGQL,
            )
    }
}
