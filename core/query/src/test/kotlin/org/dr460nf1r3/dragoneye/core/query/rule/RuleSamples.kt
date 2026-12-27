package org.dr460nf1r3.dragoneye.core.query.rule

import kotlin.time.Duration.Companion.seconds

internal fun evaluation(error: String? = null) =
    Rule.Evaluation(
        health = if (error == null) Rule.Health.OK else Rule.Health.ERROR,
        lastError = error,
        duration = 1.seconds,
        lastAt = null,
    )

internal fun alertingRule(
    name: String,
    state: Rule.State = Rule.State.INACTIVE,
    labels: Map<String, String> = emptyMap(),
    error: String? = null,
) = Rule.Alerting(
    name = name,
    expression = "up == 0",
    labels = labels,
    evaluation = evaluation(error),
    state = state,
    pendingPeriod = 10.seconds,
    annotations = emptyMap(),
    alerts = emptyList(),
)

internal fun recordingRule(
    name: String,
    error: String? = null,
) = Rule.Recording(name = name, expression = "sum(up)", labels = emptyMap(), evaluation = evaluation(error))

internal fun group(
    name: String,
    vararg rules: Rule,
) = RuleGroup(
    name = name,
    file = "rules.yml",
    interval = 5.seconds,
    evaluationDuration = 1.seconds,
    lastEvaluation = null,
    rules = rules.toList(),
)
