package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** Tells a screen reader when an answer starts and ends. A failure speaks itself with its card. */
@Composable
internal fun AnswerNews(
    state: ChatScreenState,
    modifier: Modifier = Modifier,
) {
    val text =
        when {
            state.isRunning -> R.string.assistant_chat_running
            state.lastEnd == TurnEnd.Completed -> R.string.assistant_chat_finished
            else -> R.string.assistant_chat_ended
        }
    News(isRunning = state.isRunning, text = stringResource(text), modifier = modifier)
}

/**
 * Speaks the start and the end of a work of the model with the [text] for each. The pieces between are silent, because
 * a screen reader would start again with each one.
 */
@Composable
internal fun News(
    isRunning: Boolean,
    text: String,
    modifier: Modifier = Modifier,
) {
    var hasRun by remember { mutableStateOf(false) }
    SideEffect { if (isRunning) hasRun = true }
    if (!hasRun) return
    Box(
        modifier.size(1.dp).semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = text
        },
    )
}
