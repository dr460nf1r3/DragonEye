package org.dr460nf1r3.dragoneye.feature.query.rule

import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.feature.query.listing.listedBefore
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val EVALUATED =
    Rule.Evaluation(
        health = Rule.Health.OK,
        lastError = null,
        lastAt = listedBefore(seconds = 9),
        duration = 1.2.milliseconds,
    )

internal const val DIVISION_ERROR =
    "vector contains metrics with the same labelset after applying rule labels"

internal fun alerting(
    name: String,
    state: Rule.State = Rule.State.INACTIVE,
    severity: String = "critical",
): Rule.Alerting =
    Rule.Alerting(
        state = state,
        name = name,
        labels = mapOf("severity" to severity, "team" to "infra"),
        expression = "node_filesystem_avail_bytes{fstype!=\"tmpfs\"} / node_filesystem_size_bytes < 0.05",
        annotations = mapOf("summary" to "$name on {{ \$labels.instance }}"),
        pendingPeriod = 5.minutes,
        evaluation = EVALUATED,
        alerts = if (state == Rule.State.INACTIVE) emptyList() else listOf(activeAlert(name, state)),
    )

internal fun activeAlert(
    name: String,
    state: Rule.State = Rule.State.FIRING,
    host: String = "web-1:9100",
): Rule.ActiveAlert =
    Rule.ActiveAlert(
        state = state,
        since = listedBefore(seconds = 7_500),
        value = "3.2e-02",
        labels = mapOf("alertname" to name, "instance" to host, "severity" to "critical"),
        annotations = mapOf("summary" to "$name on $host"),
    )

internal fun recording(name: String): Rule.Recording =
    Rule.Recording(
        name = name,
        expression = "sum by (instance) (rate(node_cpu_seconds_total[5m]))",
        evaluation = EVALUATED,
        labels = emptyMap(),
    )

internal fun Rule.Recording.failing(): Rule.Recording =
    copy(evaluation = EVALUATED.copy(health = Rule.Health.ERROR, lastError = DIVISION_ERROR))

internal fun ruleGroup(
    name: String,
    file: String,
    rules: List<Rule>,
): RuleGroup =
    RuleGroup(
        rules = rules,
        name = name,
        file = file,
        lastEvaluation = listedBefore(seconds = 9),
        evaluationDuration = 3.milliseconds,
        interval = 15.seconds,
    )
