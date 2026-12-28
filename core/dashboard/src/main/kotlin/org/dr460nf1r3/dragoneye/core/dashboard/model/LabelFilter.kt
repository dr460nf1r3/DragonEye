package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

private const val ALL_VALUE = "\$__all"
private const val EACH_TEXT = ".*"
private val WITHOUT_LIMIT = setOf(LabelFilter.Operator.ONE_OF to ALL_VALUE, LabelFilter.Operator.MATCHES to EACH_TEXT)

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

    /**
     * True if the filter does not limit anything, so no query has it.
     * Ported from `packages/scenes/src/variables/adhoc/AdHocFiltersVariable.tsx` of Grafana Scenes 9.3.0 (Apache-2.0).
     */
    val isMatchAll: Boolean
        get() = values.any { operator to it in WITHOUT_LIMIT }

    /** True if a query must have the filter. */
    val isEffective: Boolean
        get() = isComplete && !isMatchAll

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
