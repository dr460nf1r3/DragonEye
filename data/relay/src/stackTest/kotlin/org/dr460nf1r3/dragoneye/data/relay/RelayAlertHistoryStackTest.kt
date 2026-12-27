package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** The real client of the app reads what the real Alertmanager sent to the real relay. */
class RelayAlertHistoryStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile
    private val app =
        Authentication(
            transport =
                Transport(TestStack.client(), FakeTransportTrust(TestStack.trustManager), FakeLocalNetworkAccess()),
            storage = FakeSealedStorage(),
            clock = clock,
            logger = FakeLogger(),
        )
    private val history = RelayAlertHistory(app.relayHttp)
    private val alert = StackAlert(mapOf("severity" to "critical"))
    private val oneHour = Duration.ofHours(1)
    private val query =
        clock.instant().let { now ->
            HistoryQuery(
                range = TimeRange(start = now - oneHour, end = now + oneHour),
                matchers = listOf(LabelMatcher(name = "alertname", value = alert.name)),
            )
        }

    @Test
    fun `finds an alert while it fires and after its end`() =
        runTest {
            app.relayTokens.save(profile, TestStack.relayToken).expectSuccess()

            alert.fire()
            val firing = eventually(::occurrence) { it.resolvedAt == null }
            alert.resolve()
            val resolved = eventually(::occurrence) { it.resolvedAt != null }

            assertEquals("critical", firing.labels["severity"])
            assertEquals(firing.id, resolved.id)
        }

    @Test
    fun `the relay refuses a missing and a wrong token`() =
        runTest {
            val missing = history.find(profile, query)
            app.relayTokens.save(profile, "wrong").expectSuccess()
            val wrong = history.find(profile, query)

            listOf(missing, wrong).forEach { answer ->
                assertTrue("$answer", (answer as? Outcome.Failure)?.error is StackError.Forbidden)
            }
        }

    private suspend fun occurrence() =
        history
            .find(profile, query)
            .expectSuccess()
            .occurrences
            .singleOrNull()
}
