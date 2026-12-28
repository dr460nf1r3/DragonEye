package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.component.text
import java.time.Duration
import java.time.temporal.ChronoUnit
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun SilenceCard(
    silence: Silence,
    isRunning: Boolean,
    time: ShownTime,
    onEvent: (ActionEvent) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onOpen, modifier = modifier.fillMaxWidth()) {
        CardColumn(gap = MaterialTheme.spacing.itemGap) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
                Text(silence.text(time), style = MaterialTheme.typography.titleSmall)
                Text(silence.comment, style = MaterialTheme.typography.bodyMedium)
            }
            SilenceActions(silence = silence, isRunning = isRunning, onEvent = onEvent)
        }
    }
}

@Composable
private fun SilenceActions(
    silence: Silence,
    isRunning: Boolean,
    onEvent: (ActionEvent) -> Unit,
) {
    ChipRow {
        FilledTonalButton(
            onClick = {
                onEvent(ActionEvent.Start(AlertAction.Extend(silence, SilencePeriod.ONE_HOUR)))
            },
            enabled = !isRunning,
        ) {
            Text(stringResource(R.string.alerts_extend))
        }
        OutlinedButton(
            onClick = { onEvent(ActionEvent.Start(AlertAction.EndSilence(silence))) },
            enabled = !isRunning,
        ) {
            Text(stringResource(R.string.alerts_end))
        }
    }
}

/** The annotations apart from the one that is already the title, and the rule. An address is a button. */
@Composable
internal fun Annotations(
    alert: Alert,
    onOpenLink: (String) -> Unit,
    onOpenRule: () -> Unit,
    onShowLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (links, texts) =
        alert.annotations
            .filterValues { it != alert.summary }
            .toList()
            .partition { (_, value) -> value.isLink }
    val generator = alert.generatorUrl?.takeIf { it.isLink }?.let { stringResource(R.string.alerts_generator) to it }
    Section(stringResource(R.string.alerts_annotations), modifier) {
        if (texts.isNotEmpty()) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
                    texts.forEach { (name, value) -> Fact(name, value) }
                }
            }
        }
        ChipRow {
            OutlinedButton(onOpenRule) { Text(stringResource(R.string.alerts_show_rule)) }
            OutlinedButton(onShowLogs) { Text(stringResource(R.string.alerts_show_logs)) }
            (links + listOfNotNull(generator)).forEach { (name, url) -> LinkButton(name) { onOpenLink(url) } }
        }
    }
}

@Composable
private fun LinkButton(
    text: String,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick) {
        Icon(
            painter = painterResource(Icons.drawable.ui_browser),
            contentDescription = null,
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize),
        )
        Text(text)
    }
}

// The author of a rule can write any text, and only these two open a page.
private val String?.isLink: Boolean
    get() = this != null && (startsWith("https://") || startsWith("http://")) && none(Char::isWhitespace)

@Composable
internal fun EarlierSection(
    occurrences: Occurrences,
    time: ShownTime,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.alerts_earlier), modifier) {
        when (occurrences) {
            Occurrences.Unavailable, Occurrences.Loading -> Unit
            is Occurrences.Failed -> Text(occurrences.error.message().let { "${it.title}. ${it.explanation}" })
            is Occurrences.Found -> Found(occurrences, time)
        }
        FilledTonalButton(onClick = onOpenHistory) { Text(stringResource(R.string.alerts_all_occurrences)) }
    }
}

@Composable
private fun Found(
    occurrences: Occurrences.Found,
    time: ShownTime,
) {
    if (occurrences.list.isEmpty()) Text(stringResource(R.string.alerts_no_earlier))
    occurrences.list.forEach { occurrence ->
        val start = time.moment(occurrence.startedAt)
        val duration = occurrence.resolvedAt?.let { Duration.between(occurrence.startedAt, it) }
        Text(
            text =
                if (duration == null) {
                    stringResource(R.string.alerts_no_end, start)
                } else {
                    val length = timeText(time.zone).duration(duration, smallest = ChronoUnit.SECONDS)
                    stringResource(R.string.alerts_lasted, start, length)
                },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
