package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import java.time.Duration
import kotlin.time.toJavaDuration

private const val NAME_LABEL = "alertname"
private const val SEVERITY_LABEL = "severity"
private const val FIRING = "firing"
private const val TEMPLATE = "{{"
private val NEEDED =
    compareByDescending<ChartEvent.AlertState> { it.isActive }.thenByDescending { it.start }

/** All that Prometheus knows about the alerts of the charts. The [seriesOf] gives the series for a rule. */
internal class AlertHistory(
    private val active: ActiveAlerts,
    private val seriesOf: Map<Rule.Alerting, AlertSeries>,
) {
    /** Of too many states, the ones that are active and then the newest ones stay. */
    fun statesFor(charts: Map<PanelKey, List<ChartRule>>): AlertStates {
        val all = charts.mapValues { (_, rules) -> rules.flatMap { statesOf(it, rules) } }
        return AlertStates(
            byPanel = all.filterValues { it.isNotEmpty() }.mapValues { (_, states) -> mostNeeded(states) },
            isIncomplete =
                active.isFull || seriesOf.values.any { it.isFull } || all.values.any { it.size > MOST_EVENTS },
        )
    }

    private fun mostNeeded(states: List<ChartEvent.AlertState>): List<ChartEvent.AlertState> {
        val shown = if (states.size > MOST_EVENTS) states.sortedWith(NEEDED).take(MOST_EVENTS) else states
        return shown.sortedBy { it.start }
    }

    private fun statesOf(
        chartRule: ChartRule,
        rules: List<ChartRule>,
    ): List<ChartEvent.AlertState> {
        val rule = chartRule.rule
        val series = seriesOf.getValue(rule)
        val own = (series.labels + active.times.keys).filter { it.belongTo(rule) }
        val common =
            own
                .map { it.entries }
                .reduceOrNull { shared, labels -> shared.intersect(labels) }
                .orEmpty()
                .map { it.key } + STATE_LABEL
        return own.filter { ownerOf(it, rules) == chartRule }.flatMap { labels ->
            val isFiring = labels[STATE_LABEL] == FIRING
            val wait = if (isFiring) rule.pendingPeriod.toJavaDuration() else Duration.ZERO
            series.periodsOf(labels, active).map { period ->
                val since = series.startOf(labels, period, wait)
                val until = series.steps.until
                ChartEvent.AlertState(
                    start = (since ?: period.start).coerceAtMost(until),
                    end = if (period.isActive) until else period.end.coerceAtMost(until),
                    name = rule.name,
                    severity = labels[SEVERITY_LABEL],
                    isFiring = isFiring,
                    labels = labels - common.toSet(),
                    expression = rule.expression,
                    isStartKnown = since != null || period.start > series.steps.first,
                    isActive = period.isActive,
                )
            }
        }
    }

    // Prometheus does not say which of two rules with the same name gave an alert. The one with the most fixed labels
    // is the most probable one. Of two equal ones it is the one with the longest step, which has no gaps.
    private fun ownerOf(
        labels: Map<String, String>,
        rules: List<ChartRule>,
    ): ChartRule? =
        rules
            .filter { labels.belongTo(it.rule) && it.isAbout(labels) }
            .maxWithOrNull(
                compareBy({ it.rule.labels.count { label -> TEMPLATE !in label.value } }, { stepOf(it.rule) }),
            )

    private fun stepOf(rule: Rule.Alerting) = seriesOf.getValue(rule).steps.step
}

// A label with a template has another value for each alert, so only the server knows it.
private fun Map<String, String>.belongTo(rule: Rule.Alerting): Boolean =
    this[NAME_LABEL] == rule.name && rule.labels.all { (name, value) -> TEMPLATE in value || this[name] == value }
