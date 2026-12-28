package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.logs.hasLogLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.logs.logql.hasLineContent

/**
 * A log line is data of the user, so the device must not store an answer with a part of one. This is the only rule for
 * it, and each place that stores an answer uses it. The [targets] are the queries as the server got them.
 */
internal fun Panel.hasLogLines(
    targets: List<Target>,
    data: PanelData,
): Boolean = canHaveLogLines(targets) || data.frames.any { it.hasLogLines() }

/**
 * The part of the rule that needs no answer. An expression gives the answer of a query under its own name, so one such
 * query is enough.
 */
internal fun Panel.canHaveLogLines(targets: List<Target>): Boolean =
    content is PanelContent.Logs || content is LogsTableContent ||
        targets.any { if (it.loki == null) it.hasUnknownSource else hasLineContent(it.expression) }

/** The same for the panels whose results the [panel] shows. */
internal fun DashboardView.canHaveLogLines(
    panel: Panel,
    period: QueryPeriod,
): Boolean =
    resolved.sourcesOf(panel).any { source ->
        requestFor(source, period)?.let { source.canHaveLogLines(it.targets) } ?: false
    }

/** The [panel] and each panel whose result is a part of its result. */
internal fun ResolvedDashboard.sourcesOf(
    panel: Panel,
    known: Set<Panel> = emptySet(),
): Set<Panel> =
    if (panel in known) {
        known
    } else {
        panel.targets
            .mapNotNull { target -> target.shared?.let { panelWith(it.id) } }
            .fold(known + panel) { found, source -> sourcesOf(source, found) }
    }
