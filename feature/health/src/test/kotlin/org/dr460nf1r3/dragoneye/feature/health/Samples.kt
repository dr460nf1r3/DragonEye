package org.dr460nf1r3.dragoneye.feature.health

import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.Cluster
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.Peer
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus.State
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics.Failures
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.health.stack.ProfileHealth
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import java.time.Duration
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-06-09T10:15:00Z")

private val STARTED = NOW - Duration.ofDays(12) - Duration.ofHours(5) - Duration.ofMinutes(3)
private val LOADED = ConfigurationReload(isSuccessful = true, loadedAt = NOW - Duration.ofDays(3))
private val REFUSED = LOADED.copy(isSuccessful = false)

private val CLUSTER =
    Cluster(
        State.READY,
        listOf(Peer(name = "a", address = "10.0.0.1:9094"), Peer(name = "b", address = "10.0.0.2:9094")),
    )
private val ALERTMANAGER = AlertmanagerStatus(version = "0.34.0", startedAt = STARTED, cluster = CLUSTER)

private fun prometheus(): PrometheusHealth {
    val health = FakePrometheusHealthSource().health
    return health.copy(
        runtime = health.runtime.change { it.copy(startedAt = STARTED, configuration = LOADED) },
        storage = Reading.Known(PrometheusHealth.Storage(series = 1_240_000, bytes = 3_400_000_000)),
    )
}

internal val HEALTHY =
    StackHealth(
        grafana = Reading.Known(GrafanaHealth(version = "13.4.0", isDatabaseWorking = true)),
        prometheus = prometheus(),
        alertmanager =
            StackHealth.AlertmanagerHealth(
                status = Reading.Known(ALERTMANAGER),
                metrics = AlertmanagerMetrics(Reading.Known(LOADED), failures = Reading.Known(emptyList())),
            ),
        relay =
            Reading.Known(
                RelayStatus(
                    version = "0.3.0",
                    startedAt = NOW - Duration.ofMinutes(125),
                    lastWebhookAt = NOW - Duration.ofMinutes(4),
                ),
            ),
    )

/** Each value that a service can give is a problem, but all services answer. */
internal val PROBLEMS =
    HEALTHY.copy(
        grafana = Reading.Known(GrafanaHealth(version = null, isDatabaseWorking = false)),
        prometheus =
            HEALTHY.prometheus.copy(
                runtime = HEALTHY.prometheus.runtime.change { it.copy(configuration = REFUSED, corruptions = 1) },
                targets = Reading.Known(Share(failed = 2, total = 12)),
                rules = Reading.Known(Share(failed = 1, total = 40)),
            ),
        alertmanager =
            StackHealth.AlertmanagerHealth(
                status = Reading.Known(ALERTMANAGER.copy(cluster = CLUSTER.copy(state = State.SETTLING))),
                metrics =
                    AlertmanagerMetrics(
                        configuration = Reading.Known(REFUSED),
                        failures = Reading.Known(listOf(Failures("webhook", count = 12), Failures("email", count = 3))),
                    ),
            ),
        relay = HEALTHY.relay.change { it.copy(failingTasks = listOf("comparison", "cleanup")) },
    )

/** All that Grafana and the relay can refuse. */
internal fun refused(reason: String?): StackHealth {
    val hidden = Reading.NotPermitted(reason)
    return HEALTHY.copy(
        prometheus = allAre(hidden).prometheus.copy(version = HEALTHY.prometheus.version),
        alertmanager = StackHealth.AlertmanagerHealth(hidden, AlertmanagerMetrics(hidden, hidden)),
        relay = hidden,
    )
}

/** All services give the same [reading]. */
internal fun allAre(reading: Reading<Nothing>) =
    StackHealth(
        grafana = reading,
        prometheus =
            PrometheusHealth(
                version = reading,
                runtime = reading,
                storage = reading,
                targets = reading,
                rules = reading,
            ),
        alertmanager = StackHealth.AlertmanagerHealth(reading, AlertmanagerMetrics(reading, reading)),
        relay = reading,
    )

internal fun <T> Reading<T>.change(change: (T) -> T): Reading<T> =
    if (this is Reading.Known) Reading.Known(change(value)) else this

internal fun loaded(health: StackHealth) = FeedState.Loaded(ProfileHealth("Home", health), DataTime(NOW))
