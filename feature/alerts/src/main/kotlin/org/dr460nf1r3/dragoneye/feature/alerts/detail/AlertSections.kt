package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.component.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.component.moment
import org.dr460nf1r3.dragoneye.feature.alerts.component.summary
import org.dr460nf1r3.dragoneye.feature.alerts.component.text
import java.time.Duration

@Composable
internal fun Section(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(top = 20.dp),
    ) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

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
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(16.dp)) {
            Text(silence.text(time), style = MaterialTheme.typography.titleSmall)
            Text(silence.comment, style = MaterialTheme.typography.bodyMedium)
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

/** The annotations apart from the one that is already the title. An address is a button. */
@Composable
internal fun Annotations(
    alert: Alert,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (links, texts) =
        alert.annotations
            .filterValues { it != alert.summary }
            .toList()
            .partition { (_, value) -> value.isLink }
    val generator = alert.generatorUrl?.takeIf { it.isLink }?.let { stringResource(R.string.alerts_generator) to it }
    val buttons = links + listOfNotNull(generator)
    if (texts.isNotEmpty() || buttons.isNotEmpty()) {
        Section(R.string.alerts_annotations, modifier) {
            texts.forEach { (name, value) -> Annotation(name, value) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.forEach { (name, url) -> LinkButton(name, onClick = { onOpenLink(url) }) }
            }
        }
    }
}

@Composable
private fun Annotation(
    name: String,
    value: String,
) {
    Column {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectionContainer { Text(value, style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun LinkButton(
    text: String,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick) {
        Icon(
            painter = painterResource(R.drawable.alerts_browser),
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
    if (occurrences != Occurrences.Unavailable) {
        Section(R.string.alerts_earlier, modifier) {
            when (occurrences) {
                Occurrences.Unavailable, Occurrences.Loading -> Unit
                is Occurrences.Failed -> Text(occurrences.error.message().let { "${it.title}. ${it.explanation}" })
                is Occurrences.Found -> Found(occurrences, time)
            }
            FilledTonalButton(onClick = onOpenHistory) { Text(stringResource(R.string.alerts_all_occurrences)) }
        }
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
        val end = occurrence.resolvedAt
        Text(
            text =
                if (end == null) {
                    stringResource(R.string.alerts_no_end, start)
                } else {
                    stringResource(R.string.alerts_lasted, start, Duration.between(occurrence.startedAt, end).text())
                },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
