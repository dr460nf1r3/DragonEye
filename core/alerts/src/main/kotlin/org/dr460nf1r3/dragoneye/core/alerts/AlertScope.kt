package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable

/**
 * What the operator of a relay permits for a user. An alert is in it if all matchers of one of the [alternatives]
 * match. Without an alternative there is no alert, so an error in the configuration never opens the scope. Nothing
 * here adds an alternative, because a user must not get more than the operator permits.
 */
@Serializable
public data class AlertScope(
    val alternatives: List<List<LabelMatcher>>,
) {
    /** False if it has each alert. */
    val isLimited: Boolean
        get() = alternatives.none(List<LabelMatcher>::isEmpty)

    public companion object {
        public val EVERYTHING: AlertScope = AlertScope(listOf(emptyList()))
    }
}

/** The alerts of this scope that also match all of the [matchers]. */
public fun AlertScope.limitedTo(matchers: List<LabelMatcher>): AlertScope =
    AlertScope(alternatives.map { it + matchers })

public fun AlertScope.accepts(labels: Map<String, String>): Boolean = alternatives.any { it.matchAll(labels) }
