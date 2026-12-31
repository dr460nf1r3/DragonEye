package org.dr460nf1r3.dragoneye.core.assistant.prompt

import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.read.lineOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.labelText
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

/** The screen in English for the model. Null if there is nothing to say. */
internal fun ScreenContext.text(moments: Moments): String? =
    when (this) {
        ScreenContext.Nothing -> {
            null
        }

        is ScreenContext.Alerts -> {
            val parts = with(filter) { states + severities + receivers + matchers }
            "The list of alerts with $active active alerts. Filter: ${parts.joinToString().ifEmpty { "none" }}"
        }

        is ScreenContext.OneAlert -> {
            "One alert:\n${moments.lineOf(alert)}"
        }

        is ScreenContext.OneDashboard -> {
            "The dashboard ${text()}"
        }

        is ScreenContext.Panel -> {
            "The panel key=${key.value} ${shortLine(title)} of the dashboard ${dashboard.text()}"
        }

        is ScreenContext.Query -> {
            "The query console with ${query.language}: ${shortLine(query.expression)}, ${query.window.text()}"
        }

        is ScreenContext.Logs -> {
            "The logs of the query ${shortLine(expression)}, ${window.text()}"
        }

        is ScreenContext.Silences -> {
            "The list of silences with $active active silences."
        }
    }

private fun ScreenContext.OneDashboard.text() =
    "uid=$uid ${shortLine(title)}, ${window.text()}, variables ${labelText(values)}"

private fun TimeWindow.text() = "period $from to $to"
