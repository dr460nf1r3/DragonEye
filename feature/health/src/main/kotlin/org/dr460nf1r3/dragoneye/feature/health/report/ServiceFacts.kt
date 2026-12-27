package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics.Failures
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.feature.health.R

/** The known values of the [health] for the card of each service. */
internal class ServiceFacts(
    private val health: StackHealth,
    private val writer: FactWriter,
) {
    private val text = writer.text

    fun factsOf(service: Service): List<HealthFact> =
        when (service) {
            Service.GRAFANA -> health.grafana.facts(::grafana)
            Service.PROMETHEUS -> PrometheusFacts(writer).factsOf(health.prometheus)
            Service.ALERTMANAGER -> alertmanager(health.alertmanager)
            Service.RELAY -> health.relay.facts(::relay)
        }

    private fun grafana(grafana: GrafanaHealth): List<HealthFact> {
        val database =
            if (grafana.isDatabaseWorking) R.string.health_database_good else R.string.health_database_broken
        return listOf(
            writer.write(R.string.health_version, grafana.version ?: text.string(R.string.health_version_hidden)),
            writer.write(R.string.health_database, text.string(database), HealthProblem.GRAFANA_FAILS),
        )
    }

    private fun alertmanager(alertmanager: StackHealth.AlertmanagerHealth): List<HealthFact> {
        val (status, metrics) = alertmanager
        return status.facts(::cluster) +
            metrics.configuration.facts {
                listOf(writer.configuration(it, HealthProblem.ALERTMANAGER_CONFIGURATION))
            } +
            metrics.failures.facts { listOf(notifications(it)) }
    }

    private fun cluster(status: AlertmanagerStatus): List<HealthFact> {
        val members = status.cluster.peers.size
        val state =
            when (status.cluster.state) {
                AlertmanagerStatus.State.READY -> text.count(R.plurals.health_cluster_ready, count = members)
                AlertmanagerStatus.State.SETTLING -> text.string(R.string.health_cluster_settling)
                AlertmanagerStatus.State.DISABLED -> text.string(R.string.health_cluster_disabled)
            }
        val addresses = status.cluster.peers.joinToString("\n") { it.address }
        return listOfNotNull(
            writer.write(R.string.health_version, status.version),
            writer.uptime(status.startedAt),
            writer.write(R.string.health_cluster, state, HealthProblem.CLUSTER_NOT_READY),
            addresses.ifEmpty { null }?.let { writer.write(R.string.health_cluster_members, it) },
        )
    }

    private fun notifications(failures: List<Failures>): HealthFact {
        val hours = text.number(AlertmanagerMetrics.FAILURE_HOURS)
        val lines =
            failures.map { text.string(R.string.health_integration, it.integration, text.number(it.count)) }
        return writer.write(
            label = text.string(R.string.health_notifications_period, hours),
            value = if (lines.isEmpty()) text.string(R.string.health_none) else lines.joinToString("\n"),
            problem = HealthProblem.NOTIFICATIONS_FAIL,
        )
    }

    private fun relay(relay: RelayStatus): List<HealthFact> =
        listOfNotNull(
            writer.write(R.string.health_version, relay.version),
            writer.uptime(relay.startedAt),
            writer.write(
                label = R.string.health_webhook,
                value = relay.lastWebhookAt?.let(text::age) ?: text.string(R.string.health_webhook_none),
            ),
            relay.devices?.let { writer.write(R.string.health_devices, text.number(it)) },
            relay.failingTasks.ifEmpty { null }?.let { tasks ->
                writer.write(R.string.health_tasks, tasks.joinToString(), HealthProblem.RELAY_TASKS_FAIL)
            },
        )
}
