package org.dr460nf1r3.dragoneye.feature.assistant.chat.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ShownTurn
import org.dr460nf1r3.dragoneye.core.ui.R as Common

private val MARK = 24.dp

/** One line for all requests of an answer. It names the request that runs, and a tap opens the list. */
@Composable
internal fun SourcesLine(
    shown: ShownTurn,
    isRunning: Boolean,
    onOpen: (StepTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sources = shown.sources
    var isListOpen by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isRunning) LoadingIndicator(Modifier.size(MARK))
            if (sources.isEmpty()) {
                val hasText = shown.texts.isNotEmpty()
                val text = if (hasText) R.string.assistant_chat_running else R.string.assistant_chat_waiting
                Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
            } else {
                ListButton(shown.summary(), isListOpen) { isListOpen = !isListOpen }
            }
        }
        if (isListOpen) Sources(shown, onOpen)
    }
}

@Composable
private fun ListButton(
    text: String,
    isOpen: Boolean,
    onClick: () -> Unit,
) {
    val state = stringResource(if (isOpen) Common.string.ui_opened else Common.string.ui_closed)
    OtherButton(
        text = text,
        onClick = onClick,
        icon = if (isOpen) Common.drawable.ui_collapse else Common.drawable.ui_expand,
        isOneLine = true,
        modifier = Modifier.semantics { stateDescription = state },
    )
}

@Composable
private fun ShownTurn.summary(): String {
    val running = sources.find { it.state == StepState.Running }
    if (running != null) return running.line()
    val read = sources.count { it.state is StepState.Loaded }
    val failed = sources.count { it.state is StepState.Failed }
    val text =
        if (read == 0) {
            stringResource(R.string.assistant_chat_sources_none)
        } else {
            pluralStringResource(id = R.plurals.assistant_chat_sources, count = read, read)
        }
    return if (failed == 0) {
        text
    } else {
        pluralStringResource(id = R.plurals.assistant_chat_sources_failed, count = failed, text, failed)
    }
}

@Composable
private fun Sources(
    shown: ShownTurn,
    onOpen: (StepTarget) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        shown.sources.forEachIndexed { index, step ->
            SourceRow(step, ListItemDefaults.segmentedShapes(index = index, count = shown.sources.size), onOpen)
        }
    }
}
