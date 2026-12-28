package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.logs.isFromLoki
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.logs.logql.hasLineContent

// The types of data sources that only return metrics. Section 3 of docs/specs/offline.md has this list too.
private val METRIC_SOURCES = setOf("prometheus")

/**
 * A log line and a trace are data of the user, so the device must not store an answer with a part of one. This is the
 * only rule for it, and each place that stores an answer uses it. The [targets] are the queries as the server got them.
 */
internal fun Panel.isConfidential(
    targets: List<Target>,
    data: PanelData,
): Boolean = canBeConfidential(targets) || data.frames.any { it.isFromLoki() }

/**
 * The part of the rule that needs no answer. An expression gives the answer of a query under its own name, so one such
 * query is enough.
 */
internal fun Panel.canBeConfidential(targets: List<Target>): Boolean =
    content is PanelContent.Logs || targets.any { !it.isMetric() }

// A type that the app does not know can return anything.
private fun Target.isMetric(): Boolean =
    when {
        isServerExpression -> true
        loki != null -> !hasLineContent(expression)
        else -> sourceType in METRIC_SOURCES
    }

/** The queries as the server gets them, also for a panel without a width. The width does not count for the rule. */
internal fun DashboardView.targetsOf(
    panel: Panel,
    period: QueryPeriod,
): List<Target> = copy(widths = mapOf(panel.key to 1)).requestFor(panel, period)?.targets ?: panel.sentTargets
