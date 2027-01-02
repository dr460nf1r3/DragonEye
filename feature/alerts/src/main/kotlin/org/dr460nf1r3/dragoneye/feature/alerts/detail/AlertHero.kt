package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SplitButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.status.HeroCard
import org.dr460nf1r3.dragoneye.core.ui.status.SeverityContainer
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceEnd
import org.dr460nf1r3.dragoneye.feature.alerts.action.title
import org.dr460nf1r3.dragoneye.feature.alerts.component.RunningMark
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.startText

/** The state of the alert and the actions on it. */
@Composable
internal fun AlertHero(
    profile: ProfileId,
    alert: Alert,
    silence: Silence?,
    isRunning: Boolean,
    time: ShownTime,
    isStale: Boolean,
    onEvent: (ActionEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quiet = alert.quietReason(silence, time)
    val colors = MaterialTheme.colorScheme
    HeroCard(
        container =
            if (quiet == null) {
                colors.containerOf(alert.severity.look)
            } else {
                SeverityContainer(color = colors.surfaceContainerHigh, onColor = colors.onSurface)
            },
        title = quiet ?: stringResource(R.string.alerts_active),
        hint =
            if (isStale) {
                alert.startText(time, isStale = true)
            } else {
                stringResource(
                    R.string.alerts_since,
                    time.moment(alert.startedAt),
                    time.age(alert.startedAt, AgePosition.INSIDE),
                )
            },
        mark = { StatusMark(alert.severity.look, stringResource(alert.severity.title), size = it) },
        modifier = modifier,
    ) {
        Text(alert.summary ?: shownAlertName(alert.name), style = MaterialTheme.typography.headlineSmallEmphasized)
        Actions(
            profile = profile,
            alert = alert,
            isOnSeverity = quiet == null,
            isRunning = isRunning,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun Actions(
    profile: ProfileId,
    alert: Alert,
    isOnSeverity: Boolean,
    isRunning: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    ChipRow {
        if (alert.state != AlertState.SILENCED) {
            FirstButton(
                text = stringResource(R.string.alerts_acknowledge),
                onClick = { onEvent(ActionEvent.Start(profile, AlertAction.Acknowledge(listOf(alert)))) },
                isEnabled = !isRunning,
            )
        }
        SilenceButton(
            profile = profile,
            alert = alert,
            isOnSeverity = isOnSeverity,
            isEnabled = !isRunning,
            onEvent = onEvent,
        )
        if (isRunning) RunningMark()
    }
}

// The button opens the sheet. The menu silences at once, with a standard comment.
@Composable
private fun SilenceButton(
    profile: ProfileId,
    alert: Alert,
    isOnSeverity: Boolean,
    isEnabled: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    val comment = stringResource(R.string.alerts_default_comment)
    val periods =
        SilencePeriod.entries.map { period ->
            val silence = AlertAction.SilenceAlerts(listOf(alert), SilenceEnd.After(period), comment)
            Menu.Entry(stringResource(period.title), onClick = { onEvent(ActionEvent.Start(profile, silence)) })
        }
    SplitButton(
        text = stringResource(R.string.alerts_silence),
        onClick = { onEvent(ActionEvent.ChooseSilence(profile, listOf(alert))) },
        menu = Menu(periods),
        menuDescription = stringResource(R.string.alerts_periods),
        isEnabled = isEnabled,
        isOnSeverity = isOnSeverity,
    )
}
