package org.dr460nf1r3.dragoneye.core.logs.related

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.loki.ProxyLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The way from the alerts of `dev/stack/rules.yml` to the known lines of `dev/stack/loki-lines.json`. */
class AlertLogsStackTest {
    private val profile = TestStack.profile
    private val alerts = ProxyAlertSource(StackHttp(StackUser.VIEWER), ParserThreads())
    private val logs = ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads())

    @Test
    fun `the alert of a target that is down leads to the lines of this target`() =
        runTest {
            val alert = find("TargetDown")
            val selector = selectorFor(alert)
            assertEquals("""{instance="127.0.0.1:9199", job="missing"}""", selector)

            val query = LogQuery(source = "loki", expression = checkNotNull(selector), range = alert.logPeriod)
            val lines =
                logs
                    .lines(profile, query)
                    .first()
                    .expectSuccess()
                    .lines
            assertEquals(4, lines.size)
            assertEquals("""level=error msg="connection refused" attempt=3""", lines.first().text)
        }

    @Test
    fun `an alert about nothing that has logs leads to no selector`() =
        runTest { assertNull(selectorFor(find("AlwaysFiring"))) }

    private suspend fun selectorFor(alert: Alert): String? =
        logs
            .selectorFor(matchers = alert.logMatchers(), profile = profile, source = "loki", range = alert.logPeriod)
            .expectSuccess()

    private suspend fun find(name: String): Alert =
        eventually(read = { alerts.alerts(profile).expectSuccess().find { it.name == name } }) { true }
}
