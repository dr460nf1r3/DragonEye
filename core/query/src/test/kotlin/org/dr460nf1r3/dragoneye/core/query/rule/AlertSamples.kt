package org.dr460nf1r3.dragoneye.core.query.rule

import java.time.Instant

internal val NOON: Instant = Instant.parse("2026-12-26T12:00:00Z")

/** The start is [minutes] before noon. Null means that Prometheus did not give one. */
internal fun activeAlert(
    state: Rule.State,
    minutes: Long?,
    vararg labels: Pair<String, String>,
) = Rule.ActiveAlert(
    labels = labels.toMap(),
    annotations = emptyMap(),
    state = state,
    since = minutes?.let { NOON.minusSeconds(it * 60) },
    value = "1",
)

internal val TARGET_DOWN =
    alertingRule(
        "TargetDown",
        Rule.State.FIRING,
        labels = mapOf("severity" to "critical", "job" to "{{ \$labels.job }}"),
    ).copy(
        alerts =
            listOf(
                activeAlert(
                    Rule.State.FIRING,
                    minutes = 5,
                    "alertname" to "TargetDown",
                    "job" to "node",
                    "severity" to "critical",
                ),
                activeAlert(
                    Rule.State.PENDING,
                    minutes = 1,
                    "alertname" to "TargetDown",
                    "job" to "caddy",
                    "severity" to "critical",
                ),
            ),
    )

internal val DISK_FULL =
    alertingRule("diskFull", Rule.State.PENDING)
        .copy(
            annotations = mapOf("__dashboardUid__" to "node"),
            alerts = listOf(activeAlert(Rule.State.PENDING, minutes = 30, "alertname" to "diskFull", "mount" to "/")),
        )

internal val QUIET = alertingRule("Quiet")
