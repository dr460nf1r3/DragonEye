package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.kept.AlertKeeper
import org.dr460nf1r3.dragoneye.core.alerts.kept.alerts
import org.dr460nf1r3.dragoneye.core.alerts.kept.silences
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxySilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.CuttableConnection
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.dr460nf1r3.dragoneye.testing.stack.signInToStack
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** A phone that loses its connection, starts the app again, and gets the connection back. */
class OfflineAlertsStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile.copy(login = LoginMethod.Password)
    private val connection = CuttableConnection()
    private val logins = FakeSealedStorage()
    private val kept = FakeKeptStore()
    private val stackAlert = StackAlert(mapOf("severity" to "critical", "job" to "test"))

    @After
    fun resolve() {
        stackAlert.resolve()
    }

    @Test
    fun `the last alerts and silences stay readable, and a silence is refused and not sent later`() =
        runTest {
            val alert = readAndKeep(backgroundScope)
            val silencesBefore = checkNotNull(kept.silences(profile)).value
            connection.cut()
            val cutAt = clock.instant()
            val restarted = App()

            val attempt = KeptAttempt(clock, kept = kept::alerts, read = restarted.source::alerts)
            val reading = attempt.readings(profile, owner = null).last()
            val last = checkNotNull(reading.last)
            assertEquals(StackError.Unreachable, reading.problem)
            assertEquals(alert, last.value.find { it.fingerprint == alert.fingerprint })
            assertTrue("The age counts from ${last.readAt}", last.readAt in cutAt - Duration.ofMinutes(1)..cutAt)

            val refused = restarted.acknowledge(alert)
            assertEquals(Outcome.Failure(StackError.Unreachable), refused)

            connection.repair()
            val ids = silencesBefore.map { it.id }
            val silences = restarted.silences.silences(profile).expectSuccess()
            assertEquals(ids.toSet(), ids.intersect(silences.map { it.id }.toSet()))
            assertNull(silences.find { it.comment == stackAlert.name })
            assertEquals(AlertState.ACTIVE, restarted.alert()?.state)
        }

    private suspend fun readAndKeep(scope: CoroutineScope): Alert {
        val app = App()
        app.authentication.signInToStack(profile)
        stackAlert.fire()
        val alert = eventually(app::alert) { it.state == AlertState.ACTIVE }
        val writer = KeptWriter(kept, scope)
        val keeper = AlertKeeper(writer, clock)
        ObservedAlertSource(app.source, setOf(keeper)).alerts(profile).expectSuccess()
        keeper.onSilences(profile, app.silences.silences(profile))
        writer.flush()
        return alert
    }

    /** One start of the app. Only the files of the phone stay after it. */
    private inner class App {
        val authentication = stackAuthentication(connection, logins)
        val source = ProxyAlertSource(authentication.http, ParserThreads())
        val silences = ProxySilenceControl(authentication.http, ParserThreads())

        suspend fun alert(): Alert? =
            source.alerts(profile).expectSuccess().find { it.labels["alertname"] == stackAlert.name }

        suspend fun acknowledge(alert: Alert): Outcome<Submission> {
            val draft =
                SilenceDraft(
                    matchers = listOf(LabelMatcher(name = "alertname", value = alert.labels.getValue("alertname"))),
                    end = clock.instant() + Duration.ofMinutes(5),
                    creator = "dragon",
                    comment = stackAlert.name,
                )
            return RemoteControl(source, silences).submit(profile, draft, isConfirmed = false)
        }
    }
}
