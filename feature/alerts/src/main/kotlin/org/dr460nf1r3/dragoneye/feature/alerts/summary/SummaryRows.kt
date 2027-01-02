package org.dr460nf1r3.dragoneye.feature.alerts.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.isStale
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.isRunning
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertMark
import org.dr460nf1r3.dragoneye.feature.alerts.component.AlertNotice
import org.dr460nf1r3.dragoneye.feature.alerts.component.longest
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.startText
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks

@Composable
internal fun SummaryRows(
    alerts: SummarizedAlerts,
    state: AlertFeed.State,
    running: ActionState,
    links: AlertLinks,
    onRefresh: () -> Unit,
    onEvent: (ActionEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = alerts.profile
    val loaded = state as? AlertFeed.State.Loaded
    val time = state.shownTime(now = currentMinute())
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap), modifier = modifier) {
        if (state is AlertFeed.State.Failed) {
            ErrorCard(error = state.error, onRetry = onRefresh, onSignIn = links.common.onSignIn)
        }
        loaded?.let { AlertNotice(loaded = it, onRefresh = onRefresh, onSignIn = links.common.onSignIn) }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            alerts.alerts.forEachIndexed { index, alert ->
                SummaryRow(
                    alert = alert,
                    loaded = loaded,
                    isRunning = running.isRunning(profile, alert),
                    time = time,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = alerts.alerts.size),
                    onOpen = { links.onOpenAlert(profile, alert.fingerprint) },
                )
            }
        }
        val single = alerts.alerts.singleOrNull()?.let { loaded?.find(it) }
        if (single != null && single.state != AlertState.SILENCED) {
            SummaryActions(
                profile = profile,
                alert = single,
                isEnabled = !running.isRunning(profile, single),
                onEvent = onEvent,
            )
        }
    }
}

private fun AlertFeed.State.Loaded.find(alert: Alert): Alert? = alerts.find { it.fingerprint == alert.fingerprint }

@Composable
private fun SummaryRow(
    alert: Alert,
    loaded: AlertFeed.State.Loaded?,
    isRunning: Boolean,
    time: ShownTime,
    shapes: ListItemShapes,
    onOpen: () -> Unit,
) {
    val current = if (loaded == null) alert else loaded.find(alert)
    ListRow(
        onClick = onOpen,
        shapes = shapes,
        leadingContent = {
            if (current == null) {
                StatusMark(Severity.NEUTRAL, contentDescription = null)
            } else {
                AlertMark(current, isRunning)
            }
        },
        supportingContent = { Text(current?.stateText(loaded, time) ?: goneText(loaded, time)) },
    ) { Text(alert.summary ?: shownAlertName(alert.name)) }
}

@Composable
private fun Alert.stateText(
    loaded: AlertFeed.State.Loaded?,
    time: ShownTime,
): String {
    val silence = silencedBy.mapNotNull { loaded?.run { silences[it] } }.longest()
    val isStale = loaded?.run { this.time.isStale } == true
    return quietReason(silence, time)
        ?: if (isStale) {
            startText(time, isStale = true)
        } else {
            stringResource(R.string.alerts_severity_since, stringResource(severity.title), time.moment(startedAt))
        }
}

@Composable
private fun goneText(
    loaded: AlertFeed.State.Loaded?,
    time: ShownTime,
): String {
    val readAt = loaded?.run { this.time.readAt.takeIf { this.time.isStale } }
    return if (readAt == null) {
        stringResource(R.string.alerts_gone)
    } else {
        stringResource(R.string.alerts_gone_at, time.moment(readAt))
    }
}

@Composable
private fun SummaryActions(
    profile: ProfileId,
    alert: Alert,
    isEnabled: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    ChipRow {
        SecondButton(
            text = stringResource(R.string.alerts_acknowledge),
            onClick = { onEvent(ActionEvent.Start(profile, AlertAction.Acknowledge(listOf(alert)))) },
            isEnabled = isEnabled,
        )
        OtherButton(
            text = stringResource(R.string.alerts_silence),
            onClick = { onEvent(ActionEvent.ChooseSilence(profile, listOf(alert))) },
            isEnabled = isEnabled,
        )
    }
}
