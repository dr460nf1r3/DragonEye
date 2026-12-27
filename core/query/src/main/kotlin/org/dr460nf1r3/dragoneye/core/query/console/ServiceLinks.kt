package org.dr460nf1r3.dragoneye.core.query.console

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import java.net.URLDecoder

private const val ALERT_NAME = "alertname"
private const val TEMPLATE = "{{"
private val expressionInAddress = Regex("""[?&]g0\.expr=([^&#]+)""")

/**
 * The expression of the rule that made the alert. Prometheus writes it into the address of the alert, so the app does
 * not need the rules for it. Null if another program made the alert.
 */
public fun Alert.consoleQuery(): ConsoleQuery? {
    val match = expressionInAddress.find(generatorUrl.orEmpty()) ?: return null
    return decoded(match.groupValues.last())?.let(::ConsoleQuery)
}

public fun Rule.consoleQuery(): ConsoleQuery = ConsoleQuery(expression)

/** The matchers that find the alerts of the rule in Alertmanager. A label with a template has no fixed value. */
public fun Rule.Alerting.alertMatchers(): List<LabelMatcher> {
    val fixed = labels.filterValues { TEMPLATE !in it }
    return (mapOf(ALERT_NAME to name) + fixed).map { (label, value) -> LabelMatcher(label, value) }
}

private fun decoded(text: String): String? =
    try {
        URLDecoder.decode(text, Charsets.UTF_8)
    } catch (_: IllegalArgumentException) {
        null
    }
