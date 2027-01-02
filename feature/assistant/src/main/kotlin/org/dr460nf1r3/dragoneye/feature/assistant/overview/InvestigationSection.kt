package org.dr460nf1r3.dragoneye.feature.assistant.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** Turns the investigations on only after the user confirmed that the app then sends data by itself. */
@Composable
internal fun InvestigationSection(
    state: AssistantState.On,
    onChange: (InvestigationChoice) -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val choice = state.investigation
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.assistant_new_alerts), itemGap = MaterialTheme.spacing.partGap) {
        if (!state.areNotificationsOn) NotificationsOff(onOpenNotifications)
        SwitchRow(
            name = stringResource(R.string.assistant_investigate),
            hint = stringResource(R.string.assistant_investigate_hint),
            isOn = choice.isOn,
            onChange = { isOn -> if (isOn) isAsking = true else onChange(choice.copy(isOn = false)) },
        )
        if (choice.isOn) {
            if (!state.access.hasSuggestions) Hint(stringResource(R.string.assistant_investigate_read_only))
            SeverityChoice(choice, onChange)
            LimitChoice(choice, onChange)
        }
    }
    if (isAsking) {
        WarningDialog(
            title = stringResource(R.string.assistant_investigate_question),
            confirmLabel = stringResource(R.string.assistant_turn_on),
            onConfirm = {
                isAsking = false
                onChange(choice.copy(isOn = true))
            },
            onDismiss = { isAsking = false },
            stringResource(R.string.assistant_investigate_what, state.model.server),
            stringResource(R.string.assistant_investigate_risk),
        )
    }
}

@Composable
private fun NotificationsOff(onOpen: () -> Unit) {
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.assistant_investigate_blocked),
        explanation = stringResource(R.string.assistant_investigate_blocked_hint),
    ) {
        FirstButton(stringResource(R.string.assistant_investigate_open_notifications), onOpen)
    }
}

@Composable
private fun SeverityChoice(
    choice: InvestigationChoice,
    onChange: (InvestigationChoice) -> Unit,
) {
    LabeledChoice(stringResource(R.string.assistant_investigate_from)) {
        ConnectedChoice(
            options = InvestigationChoice.SEVERITIES,
            chosen = choice.from,
            onChoose = { onChange(choice.copy(from = it)) },
            isFilled = true,
            label = { it.startText() },
        )
    }
}

@Composable
private fun LimitChoice(
    choice: InvestigationChoice,
    onChange: (InvestigationChoice) -> Unit,
) {
    LabeledChoice(stringResource(R.string.assistant_investigate_most)) {
        ConnectedChoice(
            options = InvestigationChoice.LIMITS,
            chosen = choice.mostInOneHour,
            onChoose = { onChange(choice.copy(mostInOneHour = it)) },
            isFilled = true,
            label = { it.toString() },
        )
        Hint(stringResource(R.string.assistant_investigate_most_hint))
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun LabeledChoice(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

// The last choice has more than the alerts with another severity, so its name is not enough.
@Composable
@ReadOnlyComposable
private fun AlertSeverity.startText(): String =
    stringResource(if (this == AlertSeverity.OTHER) R.string.assistant_investigate_all else title)
