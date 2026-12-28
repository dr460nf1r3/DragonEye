package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.settings.R

/** Null is off. */
@Composable
@ReadOnlyComposable
internal fun RefreshInterval?.text(): String {
    if (this == null) return stringResource(R.string.settings_refresh_off)
    val minutes = length.toMinutes().toInt()
    val hours = length.toHours().toInt()
    return if (hours == 0) {
        pluralStringResource(id = R.plurals.settings_every_minutes, count = minutes, minutes)
    } else {
        pluralStringResource(id = R.plurals.settings_every_hours, count = hours, hours)
    }
}

internal fun BackgroundRefresh.interval(): RefreshInterval? = choices.interval.takeIf { isPossible }

/** Why nothing runs, or what the last run did. Null if the refresh is off. */
@Composable
internal fun BackgroundRefresh.status(): String? {
    val run = choices.lastRun
    return when {
        !isPossible -> stringResource(R.string.settings_refresh_impossible)
        choices.interval == null -> null
        !choices.hasStars -> stringResource(R.string.settings_refresh_no_star)
        run == null -> stringResource(R.string.settings_refresh_no_run)
        else -> run.text()
    }
}

@Composable
private fun RefreshRun.text(): String {
    val time = timeText().nearMoment(time = endedAt, now = currentMinute())
    val saved = pluralStringResource(id = R.plurals.settings_run_saved, count = dashboards, dashboards)
    val end =
        when (end) {
            RefreshRun.End.COMPLETE -> ""
            RefreshRun.End.TIME_LIMIT -> stringResource(R.string.settings_run_too_long)
            RefreshRun.End.SIGNED_OUT -> stringResource(R.string.settings_run_signed_out)
            RefreshRun.End.UNREACHABLE -> stringResource(R.string.settings_run_unreachable)
            RefreshRun.End.FAILED -> stringResource(R.string.settings_run_failed)
        }
    return stringResource(R.string.settings_run, time, saved, end).trim()
}
