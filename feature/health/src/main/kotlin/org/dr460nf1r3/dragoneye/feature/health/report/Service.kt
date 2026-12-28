package org.dr460nf1r3.dragoneye.feature.health.report

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.feature.health.R

/** The cards of the screen. The [failure] is the problem of a service that does not answer. */
internal enum class Service(
    @StringRes val label: Int,
    val failure: HealthProblem,
) {
    GRAFANA(R.string.health_grafana, HealthProblem.GRAFANA_FAILS),
    PROMETHEUS(R.string.health_prometheus, HealthProblem.PROMETHEUS_FAILS),
    ALERTMANAGER(R.string.health_alertmanager, HealthProblem.ALERTMANAGER_FAILS),
    RELAY(R.string.health_relay, HealthProblem.RELAY_FAILS),
}
