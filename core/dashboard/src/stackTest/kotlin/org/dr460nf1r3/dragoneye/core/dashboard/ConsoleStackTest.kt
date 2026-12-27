package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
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

    private suspend fun resultOf(query: ConsoleQuery): PanelData {
        val state = stateOf(query)
        assertTrue("$state", state is PanelState.Ready)
        return (state as PanelState.Ready).data
    }

    private suspend fun stateOf(query: ConsoleQuery): PanelState {
        assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))
        return Console(app.viewer).run(profile, query, WIDTH).last()
    }
}
