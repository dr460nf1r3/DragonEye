package org.dr460nf1r3.dragoneye.push.notifications

import android.content.Context
import org.dr460nf1r3.dragoneye.core.alerts.Alert

private const val MOST_LINES = 6

internal fun Context.titleOf(alert: Alert): String =
    getString(alert.severity.style.title, alert.labels["alertname"] ?: getString(R.string.notifications_unnamed))

/**
 * The summary of the first alert, and a line for each more alert. Android cuts a text without a sign if it has no space
 * for it, so the last line counts the alerts that are too many.
 */
internal fun Context.linesOf(alerts: List<Alert>): String {
    val others = alerts.drop(1)
    val hidden = others.size - MOST_LINES
    return buildList {
        alerts.first().summary?.let(::add)
        others.take(MOST_LINES).forEach { add(titleOf(it)) }
        if (hidden > 0) add(resources.getQuantityString(R.plurals.notifications_more, hidden, hidden))
    }.joinToString("\n")
}

/** Has no label and no annotation, because the lock screen shows it. */
internal fun Context.countsOf(alerts: List<Alert>): String =
    alerts
        .groupingBy { it.severity.style }
        .eachCount()
        .toSortedMap()
        .map { (style, count) -> resources.getQuantityString(style.count, count, count) }
        .joinToString()

internal val Alert.summary: String?
    get() = annotations["summary"]
