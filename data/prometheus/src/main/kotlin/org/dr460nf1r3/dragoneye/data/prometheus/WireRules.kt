package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/** The part `data` of `/api/v1/rules`. */
@Serializable
internal data class WireRules(
    val groups: List<Group>,
) {
    @Serializable
    data class Group(
        private val name: String,
        private val file: String = "",
        private val interval: Double = 0.0,
        private val evaluationTime: Double = 0.0,
        @Serializable(PrometheusTime::class)
        private val lastEvaluation: Instant = NEVER,
        private val rules: List<WireRule>,
    ) {
        fun toGroup(): RuleGroup =
            RuleGroup(
                name = name,
                file = file,
                interval = interval.seconds,
                evaluationDuration = evaluationTime.seconds,
                lastEvaluation = lastEvaluation.unlessNever(),
                rules = rules.map { it.toRule() },
            )
    }

    @Serializable
    data class WireRule(
        private val type: String,
        private val name: String,
        private val query: String,
        private val labels: Map<String, String> = emptyMap(),
        private val annotations: Map<String, String> = emptyMap(),
        private val state: String = "",
        private val duration: Double = 0.0,
        private val alerts: List<WireAlert> = emptyList(),
        private val health: String = "",
        private val lastError: String = "",
        private val evaluationTime: Double = 0.0,
        @Serializable(PrometheusTime::class)
        private val lastEvaluation: Instant = NEVER,
    ) {
        fun toRule(): Rule =
            if (type == "recording") {
                Rule.Recording(name = name, expression = query, labels = labels, evaluation = toEvaluation())
            } else {
                Rule.Alerting(
                    name = name,
                    expression = query,
                    labels = labels,
                    evaluation = toEvaluation(),
                    state = stateOf(state),
                    pendingPeriod = duration.seconds,
                    annotations = annotations,
                    alerts = alerts.map { it.toAlert() },
                )
            }

        private fun toEvaluation() =
            Rule.Evaluation(
                health =
                    when (health) {
                        "ok" -> Rule.Health.OK
                        "err" -> Rule.Health.ERROR
                        else -> Rule.Health.UNKNOWN
                    },
                lastError = lastError.ifEmpty { null },
                duration = evaluationTime.seconds,
                lastAt = lastEvaluation.unlessNever(),
            )
    }

    @Serializable
    data class WireAlert(
        private val labels: Map<String, String> = emptyMap(),
        private val annotations: Map<String, String> = emptyMap(),
        private val state: String,
        @Serializable(PrometheusTime::class)
        private val activeAt: Instant = NEVER,
        private val value: String = "",
    ) {
        fun toAlert(): Rule.ActiveAlert =
            Rule.ActiveAlert(
                labels = labels,
                annotations = annotations,
                state = stateOf(state),
                since = activeAt.unlessNever(),
                value = value,
            )
    }
}

// A rule that Prometheus has not evaluated yet has the state `unknown`.
private fun stateOf(text: String): Rule.State =
    when (text) {
        "firing" -> Rule.State.FIRING
        "pending" -> Rule.State.PENDING
        else -> Rule.State.INACTIVE
    }
