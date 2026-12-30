package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.related.selectorFor
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.promql.labelMatchersIn
import org.dr460nf1r3.dragoneye.data.loki.ProxyLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** The way from the panels of the dashboard `logs.json` to the log screen, which asks Loki without the dashboard. */
class PanelToLogsStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)
    private val loki = ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads())
    private val now = Clock.systemUTC().instant()
    private val range = TimeRange(start = now - Duration.ofDays(7), end = now)

    @Test
    fun `the query of a logs panel gives the same lines outside of the dashboard`() =
        runTest {
            val link = logsOf("Lines of an instance").single() as PanelLogs.Lines

            assertEquals("loki", link.source)
            assertEquals(5, lines(source = link.source, expression = link.expression).size)
        }

    @Test
    fun `each query of a logs panel has its own way`() =
        runTest {
            val links = logsOf("Two queries").map { it as PanelLogs.Lines }

            assertEquals(listOf("A", "B"), links.map { it.refId })
            assertEquals(listOf(1, 2), links.map { lines(source = it.source, expression = it.expression).size })
        }

    @Test
    fun `the labels of a Prometheus panel find the lines of the same job`() =
        runTest {
            val link = logsOf("Up").single() as PanelLogs.Related

            val matchers = labelMatchersIn(link.promql)
            val selector =
                loki
                    .selectorFor(matchers = matchers, profile = TestStack.profile, source = "loki", range = range)
                    .expectSuccess()
            assertEquals("""{job="node"}""", selector)
            assertEquals(5, lines(source = "loki", expression = checkNotNull(selector)).size)
        }

    private suspend fun logsOf(title: String): List<PanelLogs> {
        val resolved = app.openWithToken(profile, "dragoneye-logs")
        val panel = resolved.rows.flatMap { it.panels }.single { it.title == title }
        val view =
            DashboardView(
                profile = profile,
                resolved = resolved,
                window = resolved.dashboard.window,
                refresh = null,
                widths = emptyMap(),
            )
        return app.viewer.logs(view, panel.key)
    }

    private suspend fun lines(
        source: String,
        expression: String,
    ): List<LogLine> =
        loki
            .lines(TestStack.profile, LogQuery(source = source, expression = expression, range = range))
            .first()
            .expectSuccess()
            .lines
}
