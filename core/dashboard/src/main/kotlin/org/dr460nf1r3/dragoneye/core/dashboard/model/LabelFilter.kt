package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One condition on a label for all queries. Only [Operator.ONE_OF] and its opposite use many values. */
@Serializable
public data class LabelFilter(
    val label: String,
    val operator: Operator,
    val values: List<String>,
) {
    /** Grafana ignores a filter that the user has not finished. */
    val isComplete: Boolean
        get() = label.isNotEmpty() && values.any { it.isNotEmpty() }

    /** The [sign] is the text that an address of Grafana has. */
    public enum class Operator(
        public val sign: String,
    ) {
        EQUAL("="),
        NOT_EQUAL("!="),
        MATCHES("=~"),
        NOT_MATCHES("!~"),
        LESS("<"),
        LESS_OR_EQUAL("<="),
        GREATER(">"),
        GREATER_OR_EQUAL(">="),
        ONE_OF("=|"),
        NONE_OF("!=|"),
        ;

        public val hasManyValues: Boolean
            get() = this == ONE_OF || this == NONE_OF
    }
}
