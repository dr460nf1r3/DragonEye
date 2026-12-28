package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.logs.hasLogLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.logs.logql.hasLineContent

// The types of data sources that only return metrics. Section 3 of docs/specs/offline.md has this list too.
private val METRIC_SOURCES = setOf("prometheus")

// Tempo, Jaeger and Zipkin all name the column like this.
private const val SPAN_ID = "spanID"

/**
 * A log line is data of the user, and a span has the parameters and the headers of a request. The device must not store
 * an answer with a part of one. This is the only rule for it, and each place that stores an answer uses it. The
 * [targets] are the queries as the server got them.
 */
internal fun Panel.isConfidential(
    targets: List<Target>,
    data: PanelData,
): Boolean = canBeConfidential(targets) || data.frames.any { it.hasLogLines() || it.hasSpans() }

/**
 * The part of the rule that needs no answer. An expression gives the answer of a query under its own name, so one such
 * query is enough.
 */
internal fun Panel.canBeConfidential(targets: List<Target>): Boolean =
    content is PanelContent.Logs || content is LogsTableContent || content is TracesContent ||
        targets.any { !it.isMetric() }

/** The same for the panels whose results the [panel] shows, also for a panel without a width. */
internal fun DashboardView.canBeConfidential(
    panel: Panel,
    period: QueryPeriod,
): Boolean = resolved.sourcesOf(panel).any { it.canBeConfidential(targetsOf(it, period)) }

private fun Frame.hasSpans(): Boolean = type == Frame.Type.SPANS || fields.any { it.name == SPAN_ID }

// A type that the app does not know can return anything.
private fun Target.isMetric(): Boolean =
    when {
        isServerExpression -> true
        loki != null -> !hasLineContent(expression)
        else -> sourceType in METRIC_SOURCES
    }

// The queries as the server gets them. The width does not count for the rule.
private fun DashboardView.targetsOf(
    panel: Panel,
    period: QueryPeriod,
): List<Target> {
    val request = copy(widths = mapOf(panel.key to 1)).requestFor(panel, period)
    val targets = request?.targets ?: panel.targets.filter { it.shared == null }
    return if (panel.content.hasResult) targets else emptyList()
}
