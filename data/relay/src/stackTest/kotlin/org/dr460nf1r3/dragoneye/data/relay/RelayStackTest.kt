package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

/** The real clients of the app talk to the real relay, which has the alerts of the real Alertmanager. */
class RelayStackTest {
    private val clock = Clock.systemUTC()
    private val profile = TestStack.profile
    private val app = stackAuthentication()
    private val history = RelayAlertHistory(app.relayHttp, ParserThreads())
    private val registry = RelayDeviceRegistry(app.relayHttp)
    private val device = DeviceId.random()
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
    fun `gives the start of the relay`() =
        runTest {
            app.relayTokens.save(profile, TestStack.relayToken).expectSuccess()

            val status = HttpRelayStatusSource(app.relayHttp).status(profile).expectSuccess()

            assertTrue("$status", status.startedAt < clock.instant())
            assertTrue("$status", status.version.isNotBlank())
        }

    @Test
    fun `the token of the stack belongs to all users`() =
        runTest {
            app.relayTokens.save(profile, TestStack.relayToken).expectSuccess()

            val account = HttpRelayAccountSource(app.relayHttp).account(profile).expectSuccess()

            assertTrue("$account", account.isShared)
        }

    @Test
    fun `the relay refuses a missing and a wrong token`() =
        runTest {
            val missing = history.find(profile, query)
            val status = HttpRelayStatusSource(app.relayHttp).status(profile)
            app.relayTokens.save(profile, "wrong").expectSuccess()
            val wrong = history.find(profile, query)

            listOf(missing, wrong, status).forEach(::assertForbidden)
        }

    @Test
    fun `a device registers with the key of the relay and leaves`() =
        runTest {
            app.relayTokens.save(profile, TestStack.relayToken).expectSuccess()

            val offer = registry.offer(profile).expectSuccess()
            val endpoint =
                PushEndpoint.UnifiedPush(
                    url = "${TestStack.ntfyUrl}/${device.value}",
                    publicKey = offer.vapidKey,
                    auth = "A".repeat(22),
                )

            assertNull(offer.fcm)
            registry.register(profile, device, DeviceRegistration(endpoint)).expectSuccess()
            repeat(times = 2) { registry.remove(profile, device).expectSuccess() }
        }

    @Test
    fun `the relay refuses an endpoint without a sender and a wrong token`() =
        runTest {
            app.relayTokens.save(profile, TestStack.relayToken).expectSuccess()
            val refused = registry.register(profile, device, DeviceRegistration(PushEndpoint.Fcm("fid")))
            assertEquals(Outcome.Failure(StackError.Server(400, "The relay cannot send to this endpoint")), refused)

            app.relayTokens.save(profile, "wrong").expectSuccess()
            assertForbidden(registry.remove(profile, device))
        }

    private suspend fun occurrence() =
        history
            .find(profile, query)
            .expectSuccess()
            .occurrences
            .singleOrNull()

    private fun assertForbidden(answer: Outcome<*>) {
        assertTrue("$answer", (answer as? Outcome.Failure)?.error is StackError.Forbidden)
    }
}
