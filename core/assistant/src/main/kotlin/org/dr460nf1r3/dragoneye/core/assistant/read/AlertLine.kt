package org.dr460nf1r3.dragoneye.core.assistant.read

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.DescribedAlert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.labelText
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine

internal fun Moments.lineOf(alert: Alert): String {
    val silences = alert.silencedBy.joinToString { it.value }
    val state = if (silences.isEmpty()) alert.state.name else "${alert.state} by $silences"
    return "- ${alert.title()} $state since ${text(alert.startedAt)} fingerprint=${alert.fingerprint.value} " +
        alert.content()
}

internal fun Moments.lineOf(occurrence: AlertOccurrence): String {
    val end = occurrence.resolvedAt?.let { "resolved ${text(it)}" } ?: "no end known"
    return "- ${occurrence.title()} fired ${text(occurrence.startedAt)}, $end " + occurrence.content()
}

internal fun Moments.lineOf(silence: Silence): String =
    "- id=${silence.id.value} ${silence.state} from ${text(silence.start)} to ${text(silence.end)} " +
        "matchers=[${silence.matchers.joinToString { shortLine(it.toString()) }}] " +
        "creator=${shortLine(silence.creator)} comment=${shortLine(silence.comment)}"

private fun DescribedAlert.title() = "${shortLine(name ?: "(no name)")} [$severity]"

private fun DescribedAlert.content() =
    "labels=${labelText(labels)}" + summary?.let { " summary=${shortLine(it)}" }.orEmpty()
