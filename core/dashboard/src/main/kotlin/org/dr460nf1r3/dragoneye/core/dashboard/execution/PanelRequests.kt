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
    val values = valuesFor(panel, period) ?: return null
    val options = panel.query.interpolated(values)
    val points = pointsOf(panel)
    val targets = panel.sentTargets.map { it.copy(sourceUid = values.source(it.sourceUid)) }
    val minimum = options.minInterval ?: resolved.dashboard.scrapeIntervalOf(targets)
    return period.rangeOf(window, options)?.let { range ->
        val interval = QueryInterval.milliseconds(range, points, minimum)
        PanelRequest(
            targets =
                targets.map {
                    if (it.isServerExpression) it.calculatedWith(values, interval) else it.interpolated(values)
                },
            range = range,
            intervalMilliseconds = interval,
            maxDataPoints = points,
            zone = period.zone,
        )
    }
}

/** Null if the period of the view is not valid. */
internal fun DashboardView.valuesFor(
    panel: Panel,
    period: QueryPeriod,
): Interpolation? =
    period.rangeOf(window)?.let { shown ->
        Interpolation(resolved.variables, Globals.forDashboard(resolved.dashboard, shown, period.zone), panel.scope)
    }

// Grafana also has no minimum for a panel in which each query has its own data source.
private fun Dashboard.scrapeIntervalOf(targets: List<Target>): String {
    val source =
        targets
            .filterNot { it.isServerExpression }
            .distinctBy { it.sourceUid }
            .singleOrNull()
            ?.sourceUid
    return if (source == null) NO_MINIMUM else scrapeIntervals[source] ?: DEFAULT_SCRAPE_INTERVAL
}

internal fun QueryOptions.interpolated(values: Interpolation): QueryOptions =
    copy(
        minInterval = minInterval?.let(values::plain),
        relativeTime = relativeTime?.let(values::plain),
        timeShift = timeShift?.let(values::plain),
    )

private fun Target.interpolated(values: Interpolation): Target =
    copy(
        expression = values.expression(expression, isLogQl = loki != null),
        legend = legend?.let(values::plain),
        minStep = minStep?.let(values::plain),
    )

// No data source replaces the macros of an expression, so the web interface of Grafana does it before it sends one.
private fun Target.calculatedWith(
    values: Interpolation,
    intervalMilliseconds: Long,
): Target {
    val macros =
        mapOf("__interval" to QueryInterval.text(intervalMilliseconds), "__interval_ms" to "$intervalMilliseconds")
    val all = values.with(macros)
    return copy(expression = all.plain(expression), resampleWindow = resampleWindow?.let(all::plain))
}
