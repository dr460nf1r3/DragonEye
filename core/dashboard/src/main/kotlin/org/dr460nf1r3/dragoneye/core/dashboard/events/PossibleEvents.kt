package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard

/**
 * The charts that can have events with these [queries], before any answer. It does not look at the values of the
 * variables, so a chart can be here that never gets an event, but no chart with an event is missing.
 */
public fun ResolvedDashboard.chartsWithEvents(
    queries: List<AnnotationQuery>,
    hasAlertStates: Boolean,
): Set<PanelKey> =
    rows
        .asSequence()
        .flatMap { it.panels }
        .filter { it.hasTimeAxis }
        .filter { panel -> panel.canHaveAlerts(hasAlertStates) || queries.any { it.canReach(panel) } }
        .mapTo(mutableSetOf()) { it.key }

// Only a query of Prometheus has alert rules with the same metric.
private fun Panel.canHaveAlerts(hasAlertStates: Boolean): Boolean =
    hasAlertStates && targets.any { it.loki == null && !it.isServerExpression && it.expression.isNotBlank() }

private fun AnnotationQuery.canReach(panel: Panel): Boolean =
    isOn && source.isRunnable && panels?.includes(panel.id) != false

private val AnnotationQuery.Source.isRunnable: Boolean
    get() =
        when (this) {
            is AnnotationQuery.Source.ThisDashboard, is AnnotationQuery.Source.Prometheus -> true
            is AnnotationQuery.Source.Tagged -> tags.isNotEmpty()
            AnnotationQuery.Source.Unsupported -> false
        }
