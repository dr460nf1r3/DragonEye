package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod

private const val WIDTH_STEP = 100
private const val NO_MINIMUM = "1ms"

/** Has a query, so the panel needs an answer of the stack. */
internal val Panel.isQueried: Boolean
    get() = targets.any { it.expression.isNotBlank() }

/** The steps are coarse, so a small change of the size does not need a new query. */
internal fun DashboardView.pointsOf(panel: Panel): Int {
    val steps = (widths.getValue(panel.key) + WIDTH_STEP - 1) / WIDTH_STEP
    return panel.query.maxDataPoints?.takeIf { it > 0 } ?: steps.coerceAtLeast(1) * WIDTH_STEP
}

/** Null if the period of the view or of the panel is not valid. */
internal fun DashboardView.requestFor(
    panel: Panel,
    period: QueryPeriod,
): PanelRequest? {
    val shown = period.rangeOf(window) ?: return null
    val values =
        Interpolation(resolved.variables, Globals.forDashboard(resolved.dashboard, shown, period.zone), panel.scope)
    val options = panel.query.interpolated(values)
    val points = pointsOf(panel)
    val targets = panel.targets.filter { it.expression.isNotBlank() }.map { it.interpolated(values) }
    val minimum = options.minInterval ?: resolved.dashboard.scrapeIntervalOf(targets)
    return period.rangeOf(window, options)?.let { range ->
        PanelRequest(
            targets = targets,
            range = range,
            intervalMilliseconds = QueryInterval.milliseconds(range, points, minimum),
            maxDataPoints = points,
            zone = period.zone,
        )
    }
}

// Grafana also has no minimum for a panel in which each query has its own data source.
private fun Dashboard.scrapeIntervalOf(targets: List<Target>): String {
    val sources = targets.map { it.sourceUid }.distinct()
    return if (sources.size > 1) NO_MINIMUM else scrapeIntervals[sources.first()] ?: DEFAULT_SCRAPE_INTERVAL
}

private fun QueryOptions.interpolated(values: Interpolation): QueryOptions =
    copy(
        minInterval = minInterval?.let(values::plain),
        relativeTime = relativeTime?.let(values::plain),
        timeShift = timeShift?.let(values::plain),
    )

private fun Target.interpolated(values: Interpolation): Target =
    copy(
        sourceUid = values.source(sourceUid),
        expression = values.expression(expression),
        legend = legend?.let(values::plain),
        minStep = minStep?.let(values::plain),
    )
