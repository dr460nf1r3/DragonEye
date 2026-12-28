package org.dr460nf1r3.dragoneye.data.health

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayStatusSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** To record the answer of Grafana again, run `curl http://127.0.0.1:3000/api/health` while the test stack runs. */
class LiveStackHealthTest {
    private val profile = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org")
    private val alerts = FakeAlertSource()
    private val prometheus = FakePrometheusHealthSource()
    private val grafana = FakeAuthenticatedHttp { answer("""{"database":"ok","version":"13.4.0","commit":"NA"}""") }
    private val relay = FakeRelayStatusSource()
    private val source =
        LiveStackHealth(
            grafana = GrafanaHealthSource(grafana),
            prometheus = prometheus,
            alerts = alerts,
            relay = relay,
        )

    @Test
    fun `reads all services`() =
        runTest {
            val health = source.read(profile)

            assertEquals(Reading.Known(GrafanaHealth("13.4.0", isDatabaseWorking = true)), health.grafana)
            assertEquals(prometheus.health, health.prometheus)
            assertEquals(Reading.Known(alerts.status), health.alertmanager.status)
            assertEquals(prometheus.alertmanager, health.alertmanager.metrics)
            assertEquals(Reading.Known(relay.answer.expectSuccess()), health.relay)
            assertEquals(ApiRequest(ApiRequest.Method.GET, "/api/health"), grafana.requests.single())
        }

    @Test
    fun `a Grafana that hides its version is still healthy`() =
        runTest {
            grafana.answer = { answer("""{"database": "failing"}""") }

            val health = source.read(profile).grafana

            assertEquals(Reading.Known(GrafanaHealth(version = null, isDatabaseWorking = false)), health)
        }

    @Test
    fun `a service that the profile does not have is not an error`() =
        runTest {
            val health = source.read(profile.copy(alertmanagerUid = null, relayUrl = null))

            assertEquals(Reading.NotConfigured, health.alertmanager.status)
            assertEquals(Reading.NotConfigured, health.alertmanager.metrics.failures)
            assertEquals(Reading.NotConfigured, health.relay)
            assertEquals(0, relay.reads)
        }

    @Test
    fun `an error stays in its part`() =
        runTest {
            grafana.answer = { Outcome.Failure(StackError.Server(503, message = null)) }
            alerts.error = StackError.Forbidden("Needs Editor")
            relay.answer = Outcome.Failure(StackError.Unreachable)

            val health = source.read(profile)

            assertEquals(Reading.Failed(StackError.Server(503, message = null)), health.grafana)
            assertEquals(Reading.NotPermitted("Needs Editor"), health.alertmanager.status)
            assertEquals(Reading.Failed(StackError.Unreachable), health.relay)
            assertEquals(prometheus.health, health.prometheus)
        }

    @Test
    fun `an older relay has no status`() =
        runTest {
            relay.answer = Outcome.Failure(StackError.NotFound)

            assertEquals(Reading.NotAvailable, source.read(profile).relay)
        }

    @Test
    fun `an answer that is not a status is malformed`() =
        runTest {
            listOf("<html>", "{}").forEach { body ->
                grafana.answer = { answer(body) }

                val error = (source.read(profile).grafana as Reading.Failed).error
                assertTrue("$body: $error", error is StackError.Malformed)
            }
        }

    private fun answer(body: String) = Outcome.Success(ApiResponse(200, body))
}
