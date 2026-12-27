package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

internal val HealthProblem.service: Service
    get() =
        when (this) {
            HealthProblem.GRAFANA_FAILS -> Service.GRAFANA

            HealthProblem.PROMETHEUS_FAILS,
            HealthProblem.PROMETHEUS_CONFIGURATION,
            HealthProblem.STORAGE_DAMAGED,
            HealthProblem.TARGETS_DOWN,
            HealthProblem.RULES_FAIL,
            -> Service.PROMETHEUS

            HealthProblem.ALERTMANAGER_FAILS,
            HealthProblem.ALERTMANAGER_CONFIGURATION,
            HealthProblem.CLUSTER_NOT_READY,
            HealthProblem.NOTIFICATIONS_FAIL,
            -> Service.ALERTMANAGER

            HealthProblem.RELAY_FAILS,
            HealthProblem.RELAY_TASKS_FAIL,
            -> Service.RELAY
        }

/** Critical means that data or a notification can already be lost. */
internal val HealthProblem.severity: Severity
    get() =
        when (this) {
            HealthProblem.GRAFANA_FAILS,
            HealthProblem.PROMETHEUS_FAILS,
            HealthProblem.ALERTMANAGER_FAILS,
            HealthProblem.RELAY_FAILS,
            HealthProblem.STORAGE_DAMAGED,
            HealthProblem.NOTIFICATIONS_FAIL,
            -> Severity.CRITICAL

            HealthProblem.PROMETHEUS_CONFIGURATION,
            HealthProblem.ALERTMANAGER_CONFIGURATION,
            HealthProblem.TARGETS_DOWN,
            HealthProblem.RULES_FAIL,
            HealthProblem.CLUSTER_NOT_READY,
            HealthProblem.RELAY_TASKS_FAIL,
            -> Severity.WARNING
        }
