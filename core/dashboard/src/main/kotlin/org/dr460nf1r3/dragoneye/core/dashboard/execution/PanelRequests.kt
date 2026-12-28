package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.QueryLanguage
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.globalsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.language
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.mapOrFail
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
import org.dr460nf1r3.dragoneye.core.model.then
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
            val values = view.valuesFor(panel, period)
            val options = values?.let(panel.query::interpolated)
            val range = options?.let { period.rangeOf(view.window, it) }
            if (values == null || range == null) return Outcome.Failure(invalidPeriod(view.window))
            val points = view.pointsOf(panel)
            val dashboard = view.resolved.dashboard
            val targets = panel.sentTargets.map { it.copy(sourceUid = values.source(it.sourceUid)) }
            val interval =
                QueryInterval.milliseconds(range, points, options.minInterval ?: dashboard.scrapeIntervalOf(targets))
            val sent =
                targets.mapOrFail { target ->
                    if (target.isServerExpression) {
                        target.calculatedWith(values, interval).then { calculated ->
                            Outcome.Success(FilterValues.Filtered(calculated, isComplete = true))
                        }
                    } else {
                        filtered(target, values, dashboard)
                    }
                }
            return sent.then { filtered ->
                val request =
                    PanelRequest(
                        targets = filtered.map { it.target },
                        range = range,
                        intervalMilliseconds = interval,
                        maxDataPoints = points,
                        zone = period.zone,
                    )
                Outcome.Success(Prepared(request, filtered.filterNot { it.isComplete }.map { it.target.refId }))
            }
        }

        private fun filtered(
            target: Target,
            values: Interpolation,
            dashboard: Dashboard,
        ): Outcome<FilterValues.Filtered> =
            target.interpolated(values).then { sent ->
                Outcome.Success(
                    filters.applied(target = sent, written = target.expression, values = values, dashboard = dashboard),
                )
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
            val uid = view.profile.prometheusUid
            return panel.targets
                .filter { it.expression.isNotBlank() && values.source(it.sourceUid) == uid }
                .mapNotNull { asked ->
                    val target = asked.copy(sourceUid = uid)
                    val sent = filtered(target, values, view.resolved.dashboard) as? Outcome.Success
                    sent?.run {
                        PanelExpression(
                            refId = target.refId,
                            expression = value.target.expression,
                            isGraph = target.isRange,
                            window = shown,
                        )
                    }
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

/** Null if the period of the view is not valid. The texts of several panels in the memory share one [budget]. */
internal fun DashboardView.valuesFor(
    panel: Panel,
    period: QueryPeriod,
    budget: TextBudget = TextBudget(),
): Interpolation? =
    globalsOf(profile = profile, resolved = resolved, window = window, period = period)?.let { globals ->
        Interpolation(
            variables = resolved.variablesOf(panel),
            globals = globals,
            scope = panel.scope,
            budget = budget,
        )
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

private fun QueryOptions.interpolated(values: Interpolation): QueryOptions =
    copy(
        minInterval = minInterval?.let(values::plain),
        relativeTime = relativeTime?.let(values::plain),
        timeShift = timeShift?.let(values::plain),
    )

private fun Target.interpolated(values: Interpolation): Outcome<Target> =
    values.query(expression, language).then { text ->
        Outcome.Success(
            copy(expression = text, legend = legend?.let(values::plain), minStep = minStep?.let(values::plain)),
        )
    }

// No data source replaces the macros of an expression, so the web interface of Grafana does it before it sends one.
private fun Target.calculatedWith(
    values: Interpolation,
    intervalMilliseconds: Long,
): Outcome<Target> {
    val macros =
        mapOf("__interval" to QueryInterval.text(intervalMilliseconds), "__interval_ms" to "$intervalMilliseconds")
    val all = values.with(macros)
    return all.query(expression, language).then { text ->
        all.query(resampleWindow.orEmpty(), QueryLanguage.MATH).then { window ->
            Outcome.Success(copy(expression = text, resampleWindow = window.takeIf { resampleWindow != null }))
        }
    }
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
