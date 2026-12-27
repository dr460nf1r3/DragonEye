package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxySilenceControl
import org.dr460nf1r3.dragoneye.data.relay.RelayAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** The way of an operator through the real classes of the app, Grafana, Alertmanager and the relay. */
class AcknowledgeToHistoryStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile.copy(login = LoginMethod.Password)
    private val trust = FakeTransportTrust(TestStack.trustManager)
    private val authentication =
        Authentication(
            transport = Transport(TestStack.client(), trust, FakeLocalNetworkAccess()),
            storage = FakeSealedStorage(),
            clock = clock,
            logger = FakeLogger(),
        )
    private val source = ProxyAlertSource(authentication.http, ParserThreads())
    private val silences = ProxySilenceControl(authentication.http, ParserThreads())
    private val history = RelayAlertHistory(authentication.relayHttp, ParserThreads())
    private val stackAlert = StackAlert(mapOf("severity" to "critical", "job" to "test"))

    @After
    fun resolve() {
        stackAlert.resolve()
    }

    @Test
    fun `an operator acknowledges, undoes, and finds the resolved alert in the history`() =
        runTest {
            val login =
                authentication.sessions.signIn(
                    profile = profile,
                    userName = TestStack.LOCAL_USER,
                    password = TestStack.LOCAL_PASSWORD,
                )
            assertEquals(LoginResult.SignedIn, login)
            authentication.relayTokens.save(profile, TestStack.relayToken).expectSuccess()
            val user = authentication.sessions.userName(profile.id).expectSuccess()

            stackAlert.fire()
            val firing = alertIn(AlertState.ACTIVE)
            val draft = checkNotNull(SilenceDrafts(clock).acknowledge(listOf(firing), creator = user))
            RemoteControl(source, silences).submit(profile, draft, isConfirmed = false).expectSuccess()

            val silence = silenceOf(alertIn(AlertState.SILENCED))
            assertEquals("Local Editor", silence.creator)
            assertTrue(silence.isAcknowledgement)

            silences.expire(profile, silence.id).expectSuccess()
            alertIn(AlertState.ACTIVE)
            val open = eventually(::occurrence) { it.resolvedAt == null }

            stackAlert.resolve()
            val recorded = eventually(::occurrence) { it.resolvedAt != null }
            assertEquals(firing.fingerprint, recorded.fingerprint)
            assertEquals(open.id, recorded.id)
        }

    private suspend fun alertIn(state: AlertState): Alert =
        eventually(
            read = {
                source.alerts(profile).expectSuccess().find { it.labels["alertname"] == stackAlert.name }
            },
        ) { it.state == state }

    private suspend fun silenceOf(alert: Alert): Silence {
        val all = silences.silences(profile).expectSuccess()
        return all.single { it.id == alert.silencedBy.single() }
    }

    private suspend fun occurrence(): AlertOccurrence? {
        val now = clock.instant()
        val oneHour = Duration.ofHours(1)
        val matcher = LabelMatcher(name = "alertname", value = stackAlert.name)
        val query = HistoryQuery(TimeRange(start = now - oneHour, end = now + oneHour), matchers = listOf(matcher))
        return history
            .find(profile, query)
            .expectSuccess()
            .occurrences
            .singleOrNull()
    }
}
