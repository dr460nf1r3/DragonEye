package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.Cluster
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.Peer
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.State
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ProxyAlertSourceTest {
    @Test
    fun `reads the alerts`() =
        runTest {
            val http = answering(recorded("alerts"))

            val alerts = ProxyAlertSource(http, ParserThreads()).alerts(PROFILE).expectSuccess()

            val silenced =
                Alert(
                    fingerprint = Fingerprint("132905c2712edc7a"),
                    labels = mapOf("alertname" to "Recorded", "instance" to "a", "severity" to "critical"),
                    annotations = mapOf("summary" to "s"),
                    state = AlertState.SILENCED,
                    receivers = listOf("default"),
                    startedAt = Instant.parse("2026-12-27T06:25:39.748Z"),
                    silencedBy = listOf(SilenceId("b7f4cec9-512e-4afc-b421-76eb0ef976b1")),
                    generatorUrl = "https://prometheus.example.org/graph?g0.expr=up",
                )
            assertEquals(silenced, alerts.single { it.state != AlertState.ACTIVE })
            assertEquals(3, alerts.size)
            assertEquals(ApiRequest(Method.GET, "$API/alerts"), http.requests.single())
        }

    @Test
    fun `names the first reason why an alert is suppressed`() =
        runTest {
            val states =
                mapOf(
                    """"state": "suppressed", "silencedBy": ["a"], "inhibitedBy": ["b"]""" to AlertState.SILENCED,
                    """"state": "suppressed", "inhibitedBy": ["b"], "mutedBy": ["c"]""" to AlertState.INHIBITED,
                    """"state": "suppressed", "mutedBy": ["c"]""" to AlertState.MUTED,
                    """"state": "unprocessed"""" to AlertState.UNPROCESSED,
                )

            val found = states.keys.map { alerts(alertWith(it)).expectSuccess().single() }

            assertEquals(states.values.toList(), found.map { it.state })
            assertEquals(listOf(null), found.map { it.generatorUrl }.distinct())
        }

    @Test
    fun `reads the groups and the receivers`() =
        runTest {
            val group =
                ProxyAlertSource(answering(recorded("groups")), ParserThreads()).groups(PROFILE).expectSuccess().last()
            val receivers = ProxyAlertSource(answering(recorded("receivers")), ParserThreads()).receivers(PROFILE)

            assertEquals(mapOf("alertname" to "Recorded"), group.labels)
            assertEquals("default", group.receiver)
            assertEquals(listOf("a", "b"), group.alerts.map { it.labels["instance"] })
            assertEquals(Outcome.Success(listOf("default")), receivers)
        }

    @Test
    fun `asks for each kind of data at its own path`() =
        runTest {
            val http = answering("[]")
            val source = ProxyAlertSource(http, ParserThreads())

            source.groups(PROFILE)
            source.receivers(PROFILE)
            source.status(PROFILE)

            assertEquals(
                listOf("alerts/groups", "receivers", "status").map { "$API/$it" },
                http.requests.map { it.path },
            )
        }

    @Test
    fun `reads the status of a single server and of a cluster`() =
        runTest {
            val peers = """"peers": [{"name": "01", "address": "10.0.0.1:9094"}], "status": "ready""""
            val clustered = recorded("status").replace(Regex(""""peers": \[],\s*"status": "disabled""""), peers)

            val statuses =
                listOf(recorded("status"), clustered).map {
                    ProxyAlertSource(answering(it), ParserThreads()).status(PROFILE)
                }

            val single =
                AlertmanagerStatus(
                    version = "0.35.1",
                    startedAt = Instant.parse("2026-12-27T06:25:37.574Z"),
                    cluster = Cluster(State.DISABLED, peers = emptyList()),
                )
            val cluster = Cluster(State.READY, listOf(Peer(name = "01", address = "10.0.0.1:9094")))
            assertEquals(listOf(single, single.copy(cluster = cluster)).map { Outcome.Success(it) }, statuses)
        }

    @Test
    fun `an answer that is not from Alertmanager is malformed`() =
        runTest {
            val broken =
                listOf(
                    "<html>",
                    """{"alerts": []}""",
                    alertWith(""""state": "active"""").replace(oldValue = "T06", newValue = "-"),
                )

            broken.forEach { body ->
                assertTrue(body, (alerts(body) as? Outcome.Failure)?.error is StackError.Malformed)
            }
        }

    @Test
    fun `a profile without the data source sends no request`() =
        runTest {
            val http = answering("[]")

            val answer = ProxyAlertSource(http, ParserThreads()).alerts(PROFILE.copy(alertmanagerUid = null))

            assertEquals(Outcome.Failure(StackError.NotFound), answer)
            assertEquals(emptyList<ApiRequest>(), http.requests)
        }

    @Test
    fun `gives the error of the connection`() =
        runTest {
            val http = FakeAuthenticatedHttp { Outcome.Failure(StackError.Unreachable) }

            assertEquals(
                Outcome.Failure(StackError.Unreachable),
                ProxyAlertSource(http, ParserThreads()).status(PROFILE),
            )
        }

    private suspend fun alerts(body: String) = ProxyAlertSource(answering(body), ParserThreads()).alerts(PROFILE)

    private fun alertWith(status: String) =
        """[{"fingerprint": "a", "labels": {}, "annotations": {}, "receivers": [], "generatorURL": "",""" +
            """"startsAt": "2026-12-27T06:25:39.748Z", "status": {$status}}]"""
}
