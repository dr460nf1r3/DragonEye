package org.dr460nf1r3.dragoneye.feature.history.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.history.R
import org.dr460nf1r3.dragoneye.feature.history.timeline.Ending
import org.dr460nf1r3.dragoneye.feature.history.timeline.EntryText
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryActions
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryEntry

/** Everything that the relay knows about one time that an alert fired. A null [onClose] is for a pane. */
@Composable
internal fun EntryDetail(
    entry: HistoryEntry,
    text: EntryText,
    isOneAlert: Boolean,
    actions: HistoryActions,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val severity = entry.occurrence.severity
    ChoicePage(
        title = shownAlertName(entry.occurrence.name),
        onClose = onClose,
        modifier = modifier,
        explanation = text.state(entry),
        mark = { StatusMark(severity.look, contentDescription = stringResource(severity.title), size = 56.dp) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap),
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
                EndingHint(entry.ending)
                DetailActions(entry, isOneAlert, actions)
            }
            Times(entry, text)
            Annotations(entry.occurrence)
            LabelSection(
                occurrence = entry.occurrence,
                onSelect = { matcher: LabelMatcher -> actions.onAdd(matcher) }.takeUnless { isOneAlert },
            )
        }
    }
}

@Composable
private fun EndingHint(ending: Ending) {
    val hint =
        when (ending) {
            Ending.Missed -> R.string.history_missed_hint
            Ending.Unchecked -> R.string.history_unchecked_hint
            Ending.Firing, is Ending.Resolved -> return
        }
    Text(stringResource(hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// Alertmanager only knows an alert while it fires, so an alert that ended has no page.
@Composable
private fun DetailActions(
    entry: HistoryEntry,
    isOneAlert: Boolean,
    actions: HistoryActions,
) {
    val fingerprint = entry.occurrence.fingerprint
    ChipRow {
        if (entry.ending == Ending.Firing) {
            Button(onClick = { actions.onOpenAlert(fingerprint) }) { Text(stringResource(R.string.history_open_alert)) }
        }
        if (!isOneAlert) {
            FilledTonalButton(onClick = { actions.onOpenHistory(fingerprint) }) {
                Text(stringResource(R.string.history_all_times))
            }
        }
    }
}

@Composable
private fun Times(
    entry: HistoryEntry,
    text: EntryText,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        Fact(name = stringResource(R.string.history_fired_at), value = text.moment(entry.occurrence.startedAt))
        entry.occurrence.resolvedAt?.let { end ->
            Fact(name = stringResource(R.string.history_resolved_at), value = text.moment(end))
        }
        Fact(name = stringResource(R.string.history_notified_at), value = text.moment(entry.occurrence.notifiedAt))
    }
}

@Composable
private fun Annotations(occurrence: AlertOccurrence) {
    if (occurrence.annotations.isNotEmpty()) {
        Section(stringResource(R.string.history_annotations)) {
            occurrence.annotations.forEach { (name, value) -> Fact(name = name, value = value) }
        }
    }
}

@Composable
private fun LabelSection(
    occurrence: AlertOccurrence,
    onSelect: ((LabelMatcher) -> Unit)?,
) {
    Section(stringResource(R.string.history_labels)) {
        if (onSelect != null) {
            Text(
                text = stringResource(R.string.history_labels_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LabelChips(
            labels = Labels(occurrence.labels),
            onSelect = onSelect?.let { select -> { name, value -> select(LabelMatcher(name = name, value = value)) } },
        )
    }
}
