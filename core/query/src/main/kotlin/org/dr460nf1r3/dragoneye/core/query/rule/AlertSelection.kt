package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Order
import java.time.Instant

// A comma inside of quotes belongs to the value.
private val COMMA = Regex(""",(?=(?:[^"]*"[^"]*")*[^"]*$)""")
private const val DASHBOARD_ANNOTATION = "__dashboardUid__"
internal const val NAME_LABEL = "alertname"

/** The filter and the order of an alert list. */
internal class AlertSelection(
    private val content: AlertListContent,
) {
    private val matchers = matchersIn(content.matchers)

    /**
     * The rules that the panel shows, without its limit. An alert that the filter does not accept is still in its rule.
     *
     * Ported from public/app/plugins/panel/alertlist/UnifiedAlertList.tsx of Grafana 13.4.0 (AGPL-3.0-only).
     */
    fun rulesOf(
        rules: List<Rule>,
        dashboard: String,
    ): List<Rule.Alerting> =
        rules
            .filterIsInstance<Rule.Alerting>()
            .filter { it.isShownOn(dashboard) }
            .inOrder(state = { it.state }, since = { it.since }, name = { it.name })

    /** Ported from public/app/plugins/panel/alertlist/util.ts of Grafana 13.4.0 (AGPL-3.0-only). */
    fun accepts(alert: Rule.ActiveAlert): Boolean =
        alert.state.shown in content.states && matchers.all { it.matches(alert.labels) }

    /**
     * Prometheus gives the alerts of a rule in a random order, so equal ones are in the order of their labels.
     *
     * Ported from public/app/features/alerting/unified/utils/misc.ts of Grafana 13.4.0 (AGPL-3.0-only).
     */
    fun alertsOf(alerts: List<Rule.ActiveAlert>): List<Rule.ActiveAlert> =
        alerts
            .filter(::accepts)
            .sortedBy { it.labelText }
            .inOrder(state = { it.state }, since = { it.since }, name = { it.labelText })

    private fun Rule.Alerting.isShownOn(dashboard: String): Boolean =
        (!content.isOfDashboard || annotations[DASHBOARD_ANNOTATION] == dashboard) &&
            name.contains(content.name, ignoreCase = true) &&
            state.shown in content.states &&
            (alerts.any(::accepts) || isShownWithoutAlerts())

    private fun Rule.Alerting.isShownWithoutAlerts() =
        content.hasQuietRules && state == Rule.State.INACTIVE && content.matchers.isEmpty()

    // The order from the newest starts with the ones without a start, as in Grafana.
    private fun <T> List<T>.inOrder(
        state: (T) -> Rule.State,
        since: (T) -> Instant?,
        name: (T) -> String,
    ): List<T> =
        when (content.order) {
            Order.NAME -> sortedBy { name(it).lowercase() }
            Order.NAME_REVERSED -> sortedByDescending { name(it).lowercase() }
            Order.IMPORTANCE -> sortedBy { state(it) }
            Order.OLDEST -> sortedBy { since(it) ?: Instant.MAX }
            Order.NEWEST -> sortedByDescending { since(it) ?: Instant.MAX }
        }
}

/** The start of the oldest alert. */
internal val Rule.Alerting.since: Instant? get() = alerts.mapNotNull { it.since }.minOrNull()

internal val Rule.State.shown: AlertListContent.State
    get() =
        when (this) {
            Rule.State.FIRING -> AlertListContent.State.FIRING
            Rule.State.PENDING -> AlertListContent.State.PENDING
            Rule.State.INACTIVE -> AlertListContent.State.INACTIVE
        }

private val Rule.ActiveAlert.labelText: String
    get() = labels.toSortedMap().entries.joinToString { (name, value) -> "$name=$value" }

/**
 * A text with an error in it gives no matcher, so the panel shows all alerts.
 *
 * Ported from public/app/features/alerting/unified/utils/matchers.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun matchersIn(text: String): List<LabelMatcher> {
    val parts =
        text
            .trim()
            .removePrefix("{")
            .removeSuffix("}")
            .split(COMMA)
            .filter { it.isNotBlank() }
    val matchers = parts.mapNotNull { it.toLabelMatcher() }
    return if (matchers.size == parts.size) matchers else emptyList()
}
