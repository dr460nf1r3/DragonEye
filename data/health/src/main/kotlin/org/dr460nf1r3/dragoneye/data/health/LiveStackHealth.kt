package org.dr460nf1r3.dragoneye.data.health

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.RelayStatusSource
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.health.toReading
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Asks all services at the same time. A relay that is older than this app does not have a status, and that is not an
 * error.
 */
public class LiveStackHealth(
    private val grafana: GrafanaHealthSource,
    private val prometheus: PrometheusHealthSource,
    private val alerts: AlertSource,
    private val relay: RelayStatusSource,
) : StackHealthSource {
    override suspend fun read(profile: Profile): StackHealth =
        coroutineScope {
            val grafana = async { readGrafana(profile) }
            val prometheus = async { prometheus.health(profile) }
            val alertmanager = async { readAlertmanager(profile) }
            val relay = async { readRelay(profile) }
            StackHealth(
                grafana = grafana.await(),
                prometheus = prometheus.await(),
                alertmanager = alertmanager.await(),
                relay = relay.await(),
            )
        }

    private suspend fun readGrafana(profile: Profile): Reading<GrafanaHealth> = grafana.health(profile).toReading()

    private suspend fun readAlertmanager(profile: Profile): StackHealth.AlertmanagerHealth =
        coroutineScope {
            if (profile.alertmanagerUid == null) {
                StackHealth.AlertmanagerHealth(
                    status = Reading.NotConfigured,
                    metrics = AlertmanagerMetrics(Reading.NotConfigured, Reading.NotConfigured),
                )
            } else {
                val status = async { alerts.status(profile).toReading() }
                val metrics = async { prometheus.alertmanager(profile) }
                StackHealth.AlertmanagerHealth(status.await(), metrics.await())
            }
        }

    private suspend fun readRelay(profile: Profile): Reading<RelayStatus> {
        val reading = if (profile.relayUrl == null) Reading.NotConfigured else relay.status(profile).toReading()
        return if (reading == Reading.Failed(StackError.NotFound)) Reading.NotAvailable else reading
    }
}
