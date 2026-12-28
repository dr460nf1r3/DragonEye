package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod

/** Empty if there is no such panel or if the period is not valid. */
internal fun DashboardView.expressionsOf(
    key: PanelKey,
    period: QueryPeriod,
): List<PanelExpression> = find(key)?.let { expressionsOf(it, period) }.orEmpty()

/** The lines of a panel that shows some, or else the first of the queries that the console can run. */
internal fun DashboardView.logsOf(
    key: PanelKey,
    period: QueryPeriod,
): List<PanelLogs> {
    val panel = find(key)
    return when {
        panel == null -> emptyList()
        panel.content is PanelContent.Logs -> linesOf(panel, period)
        profile.lokiUid == null -> emptyList()
        else -> expressionsOf(panel, period).take(1).map { PanelLogs.Related(it.expression, it.window) }
    }
}

private fun DashboardView.find(key: PanelKey): Panel? =
    resolved.rows.firstNotNullOfOrNull { row -> row.panels.find { it.key == key } }

private fun DashboardView.expressionsOf(
    panel: Panel,
    period: QueryPeriod,
): List<PanelExpression> =
    queriesOf(panel, period) { target, values, shown ->
        PanelExpression(
            refId = target.refId,
            expression = values.expression(target.expression),
            isGraph = target.isRange,
            window = shown,
        ).takeIf { values.source(target.sourceUid) == profile.prometheusUid }
    }

private fun DashboardView.linesOf(
    panel: Panel,
    period: QueryPeriod,
): List<PanelLogs> =
    queriesOf(panel, period) { target, values, shown ->
        PanelLogs.Lines(
            refId = target.refId,
            expression = values.expression(target.expression, isLogQl = true),
            source = values.source(target.sourceUid),
            window = shown,
        )
    }

private fun <T : Any> DashboardView.queriesOf(
    panel: Panel,
    period: QueryPeriod,
    read: (Target, Interpolation, TimeWindow) -> T?,
): List<T> {
    val values = valuesFor(panel, period) ?: return emptyList()
    val shown = windowOf(panel.query.interpolated(values), period)
    return panel.targets.filter { it.expression.isNotBlank() }.mapNotNull { read(it, values, shown) }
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
        range.toWindow()
    }
}
