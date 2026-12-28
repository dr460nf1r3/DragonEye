package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod

/** Empty if there is no such panel or if the period is not valid. */
internal fun DashboardView.expressionsOf(
    key: PanelKey,
    period: QueryPeriod,
): List<PanelExpression> {
    val panel = resolved.rows.firstNotNullOfOrNull { row -> row.panels.find { it.key == key } }
    val values = panel?.let { valuesFor(it, period) } ?: return emptyList()
    val shown = windowOf(panel.query.interpolated(values), period)
    return panel.targets
        .filter { it.expression.isNotBlank() && values.source(it.sourceUid) == profile.prometheusUid }
        .map { target ->
            PanelExpression(
                refId = target.refId,
                expression = values.expression(target.expression),
                isGraph = target.isRange,
                window = shown,
            )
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
