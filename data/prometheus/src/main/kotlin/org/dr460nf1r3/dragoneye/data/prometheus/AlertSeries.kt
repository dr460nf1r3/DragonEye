package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import java.time.Instant

private const val NAME_LABEL = "alertname"
private const val STATE_LABEL = "alertstate"
private const val SEVERITY_LABEL = "severity"
private const val FIRING = "firing"
private const val TEMPLATE = "{{"

/** What the two queries give. The [starts] have the time at which an alert became active as their value. */
internal class AlertSeries(
    states: WireMatrix,
    starts: WireMatrix,
    private val steps: AlertSteps,
) {
    private val states = states.result
    private val starts = starts.result.associate { it.metric to it.samples }

    fun statesFor(charts: Map<PanelKey, List<ChartRule>>): AlertStates =
        AlertStates(
            byPanel =
                charts
                    .mapValues { (_, rules) -> rules.flatMap(::statesOf).sortedBy { it.start } }
                    .filterValues { it.isNotEmpty() },
            isIncomplete = states.size >= MOST_SERIES,
        )

    private fun statesOf(chartRule: ChartRule): List<ChartEvent.AlertState> {
        val rule = chartRule.rule
        val own = states.filter { it.metric.belongTo(rule) }
        val common =
            own
                .map { it.metric.entries }
                .reduceOrNull { shared, labels -> shared.intersect(labels) }
                .orEmpty()
                .map { it.key } + STATE_LABEL
        return own.filter { chartRule.isAbout(it.metric) }.flatMap { series ->
            val isFiring = series.metric[STATE_LABEL] == FIRING
            periodsOf(series.samples.keys, steps.step, steps.last).map { period ->
                ChartEvent.AlertState(
                    start = startOf(series, period, isExact = !isFiring || rule.pendingPeriod.inWholeSeconds == 0L),
                    end = period.end,
                    name = rule.name,
                    severity = series.metric[SEVERITY_LABEL],
                    isFiring = isFiring,
                    labels = series.metric - common.toSet(),
                    expression = rule.expression,
                )
            }
        }
    }

    // An alert that waits before it fires became active before the start of its firing state.
    private fun startOf(
        series: WireMatrix.Series,
        period: AlertPeriod,
        isExact: Boolean,
    ): Instant {
        val active = starts[series.metric - STATE_LABEL]?.get(period.start)
        return if (isExact && active != null) minOf(a = timeOf(active), b = period.start) else period.start
    }
}

// A label with a template has another value for each alert, so only the server knows it.
private fun Map<String, String>.belongTo(rule: Rule.Alerting): Boolean =
    this[NAME_LABEL] == rule.name && rule.labels.all { (name, value) -> TEMPLATE in value || this[name] == value }
