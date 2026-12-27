package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceEnd
import org.dr460nf1r3.dragoneye.feature.alerts.action.title
import org.dr460nf1r3.dragoneye.feature.alerts.component.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.component.age
import org.dr460nf1r3.dragoneye.feature.alerts.component.look
import org.dr460nf1r3.dragoneye.feature.alerts.component.moment
import org.dr460nf1r3.dragoneye.feature.alerts.component.name
import org.dr460nf1r3.dragoneye.feature.alerts.component.quietReason
import org.dr460nf1r3.dragoneye.feature.alerts.component.summary
import org.dr460nf1r3.dragoneye.feature.alerts.component.title

private val HERO_MARK = 56.dp

/** The state of the alert and the actions on it. */
@Composable
internal fun AlertHero(
    alert: Alert,
    silence: Silence?,
    isRunning: Boolean,
    time: ShownTime,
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
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(20.dp)) {
            Header(alert = alert, quiet = quiet, time = time)
            Text(alert.summary ?: alert.name, style = MaterialTheme.typography.headlineSmallEmphasized)
            Actions(alert = alert, isRunning = isRunning, onEvent = onEvent)
        }
    }
}

@Composable
private fun Header(
    alert: Alert,
    quiet: String?,
    time: ShownTime,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusMark(alert.severity.look, stringResource(alert.severity.title), size = HERO_MARK)
        Column(Modifier.weight(1f)) {
            Text(
                text = quiet ?: stringResource(R.string.alerts_active),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Text(
                text =
                    stringResource(
                        R.string.alerts_since,
                        time.moment(alert.startedAt),
                        time.age(alert.startedAt),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun Actions(
    alert: Alert,
    isRunning: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (alert.state != AlertState.SILENCED) {
            Button(
                onClick = { onEvent(ActionEvent.Start(AlertAction.Acknowledge(listOf(alert)))) },
                enabled = !isRunning,
            ) {
                Text(stringResource(R.string.alerts_acknowledge))
            }
        }
        SilenceButton(alert = alert, isEnabled = !isRunning, onEvent = onEvent)
        if (isRunning) {
            val description = stringResource(R.string.alerts_running)
            LoadingIndicator(Modifier.semantics { contentDescription = description })
        }
    }
}

// The button opens the sheet. The menu silences at once, with a standard comment.
@Composable
private fun SilenceButton(
    alert: Alert,
    isEnabled: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val comment = stringResource(R.string.alerts_default_comment)
    SplitButtonLayout(
        leadingButton = {
            SplitButtonDefaults.TonalLeadingButton(
                onClick = { onEvent(ActionEvent.ChooseSilence(listOf(alert))) },
                enabled = isEnabled,
            ) {
                Text(stringResource(R.string.alerts_silence))
            }
        },
        trailingButton = {
            SplitButtonDefaults.TonalTrailingButton(
                checked = isOpen,
                onCheckedChange = { isOpen = it },
                enabled = isEnabled,
            ) {
                Icon(
                    painter = painterResource(R.drawable.alerts_expand),
                    contentDescription = stringResource(R.string.alerts_periods),
                )
            }
            DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                SilencePeriod.entries.forEach { period ->
                    DropdownMenuItem(
                        text = { Text(stringResource(period.title)) },
                        onClick = {
                            isOpen = false
                            val end = SilenceEnd.After(period)
                            onEvent(ActionEvent.Start(AlertAction.SilenceAlerts(listOf(alert), end, comment)))
                        },
                    )
                }
            }
        },
    )
}
