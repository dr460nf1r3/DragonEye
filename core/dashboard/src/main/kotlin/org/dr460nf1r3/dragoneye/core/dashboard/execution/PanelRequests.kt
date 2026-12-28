package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.expression
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.globalsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.refusedIn
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.DEFAULT_SCRAPE_INTERVAL
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.FilterValues
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject

private const val WIDTH_STEP = 100
private const val NO_MINIMUM = "1ms"

/** The steps are coarse, so a small change of the size does not need a new query. */
internal fun DashboardView.pointsOf(panel: Panel): Int {
    val steps = (widths.getValue(panel.key) + WIDTH_STEP - 1) / WIDTH_STEP
    return panel.query.maxDataPoints?.takeIf { it > 0 } ?: steps.coerceAtLeast(1) * WIDTH_STEP
}

/** Puts the values of the variables and the filters into the queries of a panel. */
internal class PanelRequests
    @Inject
    constructor(
        private val filters: FilterValues,
    ) {
        /** Fails if the period of the [view] or of the [panel] is not valid, or if a query cannot have a value. */
        fun prepare(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): Outcome<Prepared> {
            val values = view.valuesFor(panel, period) ?: return Outcome.Failure(invalidPeriod(view.window))
            val refused = values.refusedBy(panel.sentTargets)
            return if (refused.isEmpty()) {
                prepare(view = view, panel = panel, period = period, values = values)
                    ?.let { Outcome.Success(it) }
                    ?: Outcome.Failure(invalidPeriod(view.window))
            } else {
                Outcome.Failure(StackError.LinkedValueRefused(refused))
            }
        }

        private fun prepare(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
            values: Interpolation,
        ): Prepared? {
            val options = panel.query.interpolated(values)
            val points = view.pointsOf(panel)
            val dashboard = view.resolved.dashboard
            val targets = panel.sentTargets.map { it.copy(sourceUid = values.source(it.sourceUid)) }
            val minimum = options.minInterval ?: dashboard.scrapeIntervalOf(targets)
            return period.rangeOf(view.window, options)?.let { range ->
                val interval = QueryInterval.milliseconds(range, points, minimum)
                val filtered =
                    targets.map { target ->
                        if (target.isServerExpression) {
                            FilterValues.Filtered(target.calculatedWith(values, interval), isComplete = true)
                        } else {
                            filters.applied(
                                target = target.interpolated(values),
                                written = target.expression,
                                values = values,
                                dashboard = dashboard,
                            )
                        }
                    }
                Prepared(
                    request =
                        PanelRequest(
                            targets = filtered.map { it.target },
                            range = range,
                            intervalMilliseconds = interval,
                            maxDataPoints = points,
                            zone = period.zone,
                        ),
                    unfiltered = filtered.filterNot { it.isComplete }.map { it.target.refId },
                )
            }
        }

        /** Empty if there is no such panel or if the period is not valid. */
        fun expressionsOf(
            view: DashboardView,
            key: PanelKey,
            period: QueryPeriod,
        ): List<PanelExpression> {
            val panel = view.resolved.panel(key)
            val values = panel?.let { view.valuesFor(it, period) } ?: return emptyList()
            val shown = view.windowOf(panel.query.interpolated(values), period)
            val asked =
                panel.targets.filter { values.refusedBy(listOf(it)).isEmpty() }.map {
                    it.copy(sourceUid = values.source(it.sourceUid))
                }
            return asked
                .filter { it.expression.isNotBlank() && it.sourceUid == view.profile.prometheusUid }
                .map { target ->
                    val filtered =
                        filters.applied(
                            target = target.interpolated(values),
                            written = target.expression,
                            values = values,
                            dashboard = view.resolved.dashboard,
                        )
                    PanelExpression(
                        refId = target.refId,
                        expression = filtered.target.expression,
                        isGraph = target.isRange,
                        window = shown,
                    )
                }
        }

        data class Prepared(
            val request: PanelRequest,
            /** The names of the queries that run without the filters. */
            val unfiltered: List<String>,
        )
    }

internal fun ResolvedDashboard.panel(key: PanelKey): Panel? =
    rows.firstNotNullOfOrNull { row -> row.panels.find { it.key == key } }

/** Null if the period of the view is not valid. */
internal fun DashboardView.valuesFor(
    panel: Panel,
    period: QueryPeriod,
): Interpolation? =
    globalsOf(profile = profile, resolved = resolved, window = window, period = period)?.let { globals ->
        Interpolation(resolved.variablesOf(panel), globals, panel.scope)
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

// A server expression is not in the language of a data source, and Grafana calculates it itself.
private fun Interpolation.refusedBy(targets: List<Target>): Set<String> =
    targets.filterNot { it.isServerExpression }.flatMapTo(mutableSetOf()) { refusedIn(it.expression) }

private fun QueryOptions.interpolated(values: Interpolation): QueryOptions =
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

// A window that ends now still moves in the console, so only a panel with its own time gets a fixed one.
private fun DashboardView.windowOf(
    options: QueryOptions,
    period: QueryPeriod,
): TimeWindow {
    val range = period.rangeOf(window, options)
    return if (range == null || range == period.rangeOf(window)) {
        window
    } else {
        TimeWindow(from = range.start.toEpochMilli().toString(), to = range.end.toEpochMilli().toString())
    }
}
