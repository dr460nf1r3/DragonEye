package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus

/** What an operator has to look at. A part that is not known is not a problem. */
public enum class HealthProblem {
    GRAFANA_FAILS,
    PROMETHEUS_FAILS,
    ALERTMANAGER_FAILS,
    RELAY_FAILS,
    PROMETHEUS_CONFIGURATION,
    ALERTMANAGER_CONFIGURATION,
    STORAGE_DAMAGED,
    TARGETS_DOWN,
    RULES_FAIL,
    CLUSTER_NOT_READY,
    NOTIFICATIONS_FAIL,
    RELAY_TASKS_FAIL,
}

/** The problems in the order of [HealthProblem], so all screens mark the same parts. */
public fun StackHealth.problems(): List<HealthProblem> {
    val checks =
        mapOf(
            HealthProblem.GRAFANA_FAILS to (isBroken(grafana) || grafana.has { !it.isDatabaseWorking }),
            HealthProblem.PROMETHEUS_FAILS to isBroken(prometheus.version),
            HealthProblem.ALERTMANAGER_FAILS to isBroken(alertmanager.status),
            HealthProblem.RELAY_FAILS to isBroken(relay),
            HealthProblem.PROMETHEUS_CONFIGURATION to prometheus.runtime.has { !it.configuration.isSuccessful },
            HealthProblem.ALERTMANAGER_CONFIGURATION to alertmanager.metrics.configuration.has { !it.isSuccessful },
            HealthProblem.STORAGE_DAMAGED to prometheus.runtime.has { it.corruptions > 0 },
            HealthProblem.TARGETS_DOWN to prometheus.targets.has { it.failed > 0 },
            HealthProblem.RULES_FAIL to prometheus.rules.has { it.failed > 0 },
            HealthProblem.CLUSTER_NOT_READY to
                alertmanager.status.has { it.cluster.state == AlertmanagerStatus.State.SETTLING },
            HealthProblem.NOTIFICATIONS_FAIL to alertmanager.metrics.failures.has { it.isNotEmpty() },
            HealthProblem.RELAY_TASKS_FAIL to relay.has { it.failingTasks.isNotEmpty() },
        )
    return HealthProblem.entries.filter { checks[it] == true }
}

private fun isBroken(reading: Reading<*>): Boolean = reading is Reading.Failed

private fun <T> Reading<T>.has(problem: (T) -> Boolean): Boolean = this is Reading.Known && problem(value)
