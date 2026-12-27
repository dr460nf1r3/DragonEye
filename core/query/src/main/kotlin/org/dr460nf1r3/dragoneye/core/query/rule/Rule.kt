package org.dr460nf1r3.dragoneye.core.query.rule

import java.time.Instant
import kotlin.time.Duration

public sealed interface Rule {
    public val name: String
    public val expression: String
    public val labels: Map<String, String>
    public val evaluation: Evaluation

    /** Writes the result of the expression as a new metric. */
    public data class Recording(
        override val name: String,
        override val expression: String,
        override val labels: Map<String, String>,
        override val evaluation: Evaluation,
    ) : Rule

    public data class Alerting(
        override val name: String,
        override val expression: String,
        override val labels: Map<String, String>,
        override val evaluation: Evaluation,
        val state: State,
        /** The time that the expression must have a result before the alert fires. */
        val pendingPeriod: Duration,
        val annotations: Map<String, String>,
        val alerts: List<ActiveAlert>,
    ) : Rule

    public data class Evaluation(
        val health: Health,
        /** Null if the last evaluation succeeded. */
        val lastError: String?,
        val duration: Duration,
        /** Null before the first evaluation. */
        val lastAt: Instant?,
    )

    /** An alert in the state that Prometheus sees. A silence is only known to Alertmanager. */
    public data class ActiveAlert(
        val labels: Map<String, String>,
        val annotations: Map<String, String>,
        val state: State,
        val since: Instant?,
        /** The result of the expression as Prometheus writes it. */
        val value: String,
    )

    public enum class State { FIRING, PENDING, INACTIVE }

    public enum class Health { OK, ERROR, UNKNOWN }
}
