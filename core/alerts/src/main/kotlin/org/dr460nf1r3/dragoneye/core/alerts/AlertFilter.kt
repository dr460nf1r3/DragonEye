package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable

/** Accepts an alert that passes each part. An empty part accepts all alerts. */
@Serializable
public data class AlertFilter(
    val states: Set<AlertState> = emptySet(),
    val severities: Set<AlertSeverity> = emptySet(),
    val receivers: Set<String> = emptySet(),
    val matchers: List<LabelMatcher> = emptyList(),
)

public fun AlertFilter.accepts(alert: Alert): Boolean =
    states.allow(alert.state) &&
        severities.allow(alert.severity) &&
        (receivers.isEmpty() || alert.receivers.any(receivers::contains)) &&
        matchers.all { it.matches(alert.labels) }

private fun <T> Set<T>.allow(value: T) = isEmpty() || value in this
