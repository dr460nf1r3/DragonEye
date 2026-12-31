package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SplitButton
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceEnd
import org.dr460nf1r3.dragoneye.feature.alerts.action.title
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.startText

private val HERO_MARK = 56.dp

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
    val container = MaterialTheme.colorScheme.containerOf(alert.severity.look)
    val quiet = alert.quietReason(silence, time)
    Surface(
        color = if (quiet == null) container.color else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (quiet == null) container.onColor else MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.extraLargeIncreased,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn {
            Header(
                alert = alert,
                quiet = quiet,
                start =
                    if (isStale) {
                        alert.startText(time, isStale = true)
                    } else {
                        stringResource(
                            R.string.alerts_since,
                            time.moment(alert.startedAt),
                            time.age(alert.startedAt, AgePosition.INSIDE),
                        )
                    },
            )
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
}

@Composable
private fun Header(
    alert: Alert,
    quiet: String?,
    start: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusMark(alert.severity.look, stringResource(alert.severity.title), size = HERO_MARK)
        Column(Modifier.weight(1f)) {
            Text(
                text = quiet ?: stringResource(R.string.alerts_active),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Text(start, style = MaterialTheme.typography.bodyMedium)
        }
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
        if (isRunning) {
            val description = stringResource(R.string.alerts_running)
            LoadingIndicator(Modifier.semantics { contentDescription = description })
        }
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
