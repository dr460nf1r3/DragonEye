package org.dr460nf1r3.dragoneye.core.health

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics.Failures
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class HealthProblemTest {
    private val source = FakePrometheusHealthSource()
    private val broken = Reading.Failed(StackError.NotFound)

    @Test
    fun `a stack that works has no problem`() =
        runTest {
            assertEquals(emptyList<HealthProblem>(), healthy().problems())
        }

    /** A Viewer cannot read most parts, and a stack without a relay is complete. */
    @Test
    fun `a part that is not known is not a problem`() =
        runTest {
            val hidden = Reading.NotPermitted(reason = null)
            val health = healthy()
            val stack =
                health.copy(
                    prometheus =
                        health.prometheus
                            .copy(targets = hidden, rules = hidden, runtime = Reading.NotAvailable),
                    relay = Reading.NotConfigured,
                )

            assertEquals(emptyList<HealthProblem>(), stack.problems())
        }

    @Test
    fun `finds each problem in the state of the services`() =
        runTest {
            val reload = ConfigurationReload(isSuccessful = false, loadedAt = Instant.EPOCH)
            val runtime = (source.health.runtime as Reading.Known).value
            source.health =
                source.health.copy(
                    runtime = Reading.Known(runtime.copy(configuration = reload, corruptions = 1)),
                    targets = Reading.Known(Share(failed = 1, total = 5)),
                    rules = Reading.Known(Share(failed = 1, total = 2)),
                )
            source.alertmanager =
                AlertmanagerMetrics(
                    configuration = Reading.Known(reload),
                    failures = Reading.Known(listOf(Failures("webhook", count = 3))),
                )
            val relay = RelayStatus(version = "0.3.0", startedAt = Instant.EPOCH, failingTasks = listOf("cleanup"))
            val stack =
                healthy(AlertmanagerStatus.State.SETTLING).copy(
                    grafana = Reading.Known(GrafanaHealth(version = null, isDatabaseWorking = false)),
                    relay = Reading.Known(relay),
                )

            val services =
                setOf(HealthProblem.PROMETHEUS_FAILS, HealthProblem.ALERTMANAGER_FAILS, HealthProblem.RELAY_FAILS)
            assertEquals(HealthProblem.entries - services, stack.problems())
        }

    @Test
    fun `finds a service that does not answer`() =
        runTest {
            val health = healthy()
            val stack =
                StackHealth(
                    grafana = broken,
                    prometheus = health.prometheus.copy(version = broken),
                    alertmanager = health.alertmanager.copy(status = broken),
                    relay = broken,
                )

            assertEquals(HealthProblem.entries.take(4), stack.problems())
        }

    private suspend fun healthy(cluster: AlertmanagerStatus.State = AlertmanagerStatus.State.READY): StackHealth {
        val status =
            AlertmanagerStatus(
                version = "0.34.0",
                startedAt = Instant.EPOCH,
                cluster = AlertmanagerStatus.Cluster(cluster, peers = emptyList()),
            )
        return StackHealth(
            grafana = Reading.Known(GrafanaHealth(version = "13.4.0", isDatabaseWorking = true)),
            prometheus = source.health(SAMPLE_PROFILE),
            alertmanager =
                StackHealth.AlertmanagerHealth(Reading.Known(status), metrics = source.alertmanager(SAMPLE_PROFILE)),
            relay = Reading.Known(RelayStatus(version = "0.3.0", startedAt = Instant.EPOCH)),
        )
    }
}
