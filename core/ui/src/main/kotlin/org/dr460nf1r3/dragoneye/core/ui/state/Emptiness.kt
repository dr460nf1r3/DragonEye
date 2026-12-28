package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.timeText

/** What a server gave without an entry. Each one needs a text for an old answer, which cannot say what is true now. */
public enum class Emptiness { ALERTS, ACTIVE_ALERTS, SILENCES, DASHBOARDS, HISTORY, TARGETS, RULES }

@Composable
public fun Emptiness.text(time: DataTime): EmptyText {
    if (!time.isStale) return currentText()
    val moment = timeText().nearMoment(time = time.readAt, now = currentMinute())
    return EmptyText(
        title = stringResource(oldTitle, moment),
        explanation = stringResource(R.string.ui_empty_old_hint),
        severity = Severity.NEUTRAL,
    )
}

/** Fills the place of the list. */
@Composable
public fun EmptyListState(
    list: Emptiness,
    time: DataTime,
    modifier: Modifier = Modifier,
) {
    val text = list.text(time)
    EmptyState(title = text.title, explanation = text.explanation, modifier = modifier, severity = text.severity)
}

private val Emptiness.oldTitle: Int
    get() =
        when (this) {
            Emptiness.ALERTS -> R.string.ui_empty_alerts_old
            Emptiness.ACTIVE_ALERTS -> R.string.ui_empty_active_alerts_old
            Emptiness.SILENCES -> R.string.ui_empty_silences_old
            Emptiness.DASHBOARDS -> R.string.ui_empty_dashboards_old
            Emptiness.HISTORY -> R.string.ui_empty_history_old
            Emptiness.TARGETS -> R.string.ui_empty_targets_old
            Emptiness.RULES -> R.string.ui_empty_rules_old
        }

@Composable
private fun Emptiness.currentText(): EmptyText {
    val (title, explanation) =
        when (this) {
            Emptiness.ALERTS -> R.string.ui_empty_alerts to R.string.ui_empty_alerts_hint
            Emptiness.ACTIVE_ALERTS -> R.string.ui_empty_active_alerts to R.string.ui_empty_active_alerts_hint
            Emptiness.SILENCES -> R.string.ui_empty_silences to R.string.ui_empty_silences_hint
            Emptiness.DASHBOARDS -> R.string.ui_empty_dashboards to R.string.ui_empty_dashboards_hint
            Emptiness.HISTORY -> R.string.ui_empty_history to R.string.ui_empty_history_hint
            Emptiness.TARGETS -> R.string.ui_empty_targets to R.string.ui_empty_targets_hint
            Emptiness.RULES -> R.string.ui_empty_rules to R.string.ui_empty_rules_hint
        }
    val isGood = this == Emptiness.ALERTS || this == Emptiness.ACTIVE_ALERTS
    return EmptyText(
        title = stringResource(title),
        explanation = stringResource(explanation),
        severity = if (isGood) Severity.OK else Severity.NEUTRAL,
    )
}
