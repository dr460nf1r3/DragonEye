package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.source
import org.dr460nf1r3.dragoneye.core.dashboard.links.linksOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

/**
 * What the user can open from a panel: its links, and the queries that another screen of the app can run. A query that
 * cannot have its values is missing.
 */
internal class PanelDetails
    @Inject
    constructor(
        private val requests: PanelRequests,
        private val periods: DashboardPeriods,
    ) {
        /** Null if there is no such panel or if the period is not valid. */
        fun linksOf(
            view: DashboardView,
            key: PanelKey,
        ): PanelLinks? = view.linksOf(key, periods.periodOf(view.resolved.dashboard))

        /** Empty if there is no such panel or if the period is not valid. */
        fun expressionsOf(
            view: DashboardView,
            key: PanelKey,
            period: QueryPeriod = periods.periodOf(view.resolved.dashboard),
        ): List<PanelExpression> =
            view.resolved
                .panel(key)
                ?.let { expressionsOf(view, it, period) }
                .orEmpty()

        /** The lines of a panel that shows some, or else the first of the queries that the console can run. */
        fun logsOf(
            view: DashboardView,
            key: PanelKey,
        ): List<PanelLogs> {
            val period = periods.periodOf(view.resolved.dashboard)
            val panel = view.resolved.panel(key)
            return when {
                panel == null -> emptyList()
                panel.content is PanelContent.Logs -> linesOf(view, panel, period)
                view.profile.lokiUid == null -> emptyList()
                else -> expressionsOf(view, panel, period).take(1).map { PanelLogs.Related(it.expression, it.window) }
            }
        }

        private fun expressionsOf(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): List<PanelExpression> =
            queriesOf(view, panel, period)
                .filter { (target, _) -> target.sourceUid == view.profile.prometheusUid }
                .map { (target, window) ->
                    PanelExpression(
                        refId = target.refId,
                        expression = target.expression,
                        isGraph = target.isRange,
                        window = window,
                    )
                }

        private fun linesOf(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): List<PanelLogs> =
            queriesOf(view, panel, period).map { (target, window) ->
                PanelLogs.Lines(
                    refId = target.refId,
                    expression = target.expression,
                    source = target.sourceUid,
                    window = window,
                )
            }

        private fun queriesOf(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): List<Pair<Target, TimeWindow>> {
            val values = view.valuesFor(panel, period) ?: return emptyList()
            val window = view.windowOf(panel.query.interpolated(values), period)
            return panel.targets
                .filter { it.expression.isNotBlank() }
                .mapNotNull { asked ->
                    val target = asked.copy(sourceUid = values.source(asked.sourceUid))
                    val sent = requests.filtered(target, values, view.resolved.dashboard) as? Outcome.Success
                    sent?.run { value.target to window }
                }
        }
    }

// A window that ends now still moves in the console, so only a panel with its own time gets a fixed one.
private fun DashboardView.windowOf(
    options: QueryOptions,
    period: QueryPeriod,
): TimeWindow {
    val range = period.rangeOf(window, options)
    return if (range == null || range == period.rangeOf(window)) window else range.toWindow()
}
